package com.evento.service;

import com.evento.dto.Api.*;
import com.evento.model.*;
import com.evento.model.Types.*;
import com.evento.repository.EventoRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.evento.exception.Problem.*;
import static com.evento.service.Catalog.require;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class Bookings {
    private final EventoRepository db;
    private final Accounts accounts;
    private final ZoneId zone;

    public Bookings(EventoRepository db, Accounts accounts, @Value("${evento.zone}") String zone) {
        this.db=db;
        this.accounts=accounts;
        this.zone=ZoneId.of(zone);
    }

    @Transactional(readOnly=true)
    public List<SeatView> availability(long id) {
        var session=bookable(require(db.find(ShowSession.class,id),"Session"),true);
        var occupied=occupied(id);
        return db.list(Seat.class,"from Seat s where s.venue.id=?1 order by s.rowLabel,s.seatNumber",session.venue.id)
            .stream().map(s->Views.seat(s,price(session,s),!occupied.contains(s.id))).toList();
    }

    public BookingView create(String email, BookingInput input) {
        var user=accounts.credentials(email);
        if (user.role!=Role.CUSTOMER) throw forbidden();
        var session=lockSession(input.sessionId());
        bookable(session,false);
        var ids=new LinkedHashSet<>(input.seatIds());
        if (ids.size()!=input.seatIds().size()) throw invalid("Select each seat only once");
        var occupied=occupied(session.id);
        var booking=new Reservation();
        booking.customer=user;
        booking.session=session;
        booking.status=BookingStatus.CONFIRMED;
        booking.createdAt=now();
        booking.total=BigDecimal.ZERO;
        var selected=new ArrayList<ReservationSeat>();
        for (var id : ids) {
            var seat=require(db.find(Seat.class,id),"Seat");
            if (!session.venue.id.equals(seat.venue.id)) throw invalid("A selected seat belongs to another venue");
            if (occupied.contains(id)) throw conflict("Seat "+Views.label(seat)+" has already been booked");
            var row=new ReservationSeat();
            row.reservation=booking;
            row.session=session;
            row.seat=seat;
            row.price=price(session,seat);
            booking.total=booking.total.add(row.price);
            selected.add(row);
        }
        if (booking.total.compareTo(new BigDecimal("9999999999.99"))>0) throw invalid("Reservation total exceeds the supported amount");
        db.insert(booking);
        for (var row : selected) {
            db.insert(row);
            var ticket=new Ticket();
            ticket.reservationSeat=row;
            ticket.code=UUID.randomUUID().toString();
            ticket.status=TicketStatus.VALID;
            db.insert(ticket);
        }
        notify(user,"Reservation #"+booking.id+" confirmed for "+session.event.title);
        return view(booking);
    }

    @Transactional(readOnly=true)
    public List<BookingView> reservations(String email,int page,int size) {
        var user=accounts.credentials(email);
        return db.page(Reservation.class,"from Reservation r where (?1='ADMIN' or (?1='CUSTOMER' and r.customer.id=?2) "
            + "or (?1='ORGANIZER' and r.session.event.organizer.id=?2)) order by r.createdAt desc,r.id desc",
            page,size,user.role.name(),user.id).stream().map(this::view).toList();
    }

    @Transactional(readOnly=true)
    public BookingView reservation(String email,long id) {
        var r=require(db.find(Reservation.class,id),"Reservation");
        authorize(accounts.credentials(email),r);
        return view(r);
    }

    public BookingView cancel(String email,long id) {
        var original=require(db.find(Reservation.class,id),"Reservation");
        var actor=accounts.credentials(email);
        authorize(actor,original);
        if (actor.role==Role.ORGANIZER) throw forbidden();
        var session=lockSession(original.session.id);
        var r=require(db.lock(Reservation.class,id),"Reservation");
        if (r.status==BookingStatus.CANCELLED) return view(r);
        if (!session.startsAt.isAfter(now())) throw conflict("Reservations can only be cancelled before the session starts");
        release(r,"Reservation #"+r.id+" cancelled");
        return view(r);
    }

    void cancelForSession(ShowSession s,String message) {
        for (var r : db.list(Reservation.class,"from Reservation r where r.session.id=?1 and r.status='CONFIRMED'",s.id))
            release(r,message);
    }

    @Transactional(readOnly=true)
    public TicketView ticket(String email,String code) {
        var ticket=ticketByCode(code);
        authorize(accounts.credentials(email),ticket.reservationSeat.reservation);
        var line=ticket.reservationSeat;
        var s=line.session;
        return new TicketView(ticket.code,ticket.status,s.event.title,s.startsAt,s.venue.name,
            Views.label(line.seat),line.seat.category,qr(ticket.code));
    }

    @Transactional(readOnly=true)
    public Verification verify(String code) {
        var ticket=ticketByCode(code);
        return new Verification(ticket.code,ticket.status);
    }

    @Transactional(readOnly=true)
    public List<NotificationView> notifications(String email,int page,int size) {
        var user=accounts.credentials(email);
        return db.page(Notification.class,"from Notification n where n.user.id=?1 order by n.createdAt desc,n.id desc",page,size,user.id)
            .stream().map(Bookings::notificationView).toList();
    }

    public NotificationView read(String email,long id) {
        var n=require(db.lock(Notification.class,id),"Notification");
        if (!n.user.id.equals(accounts.credentials(email).id)) throw missing("Notification");
        if (n.readAt==null) n.readAt=now();
        return notificationView(n);
    }

    private void release(Reservation r,String message) {
        r.status=BookingStatus.CANCELLED;
        for (var t : tickets(r)) {
            t.reservationSeat.releasedAt=now();
            t.status=TicketStatus.CANCELLED;
        }
        notify(r.customer,message);
    }

    private void notify(User user,String message) {
        var n=new Notification();
        n.user=user;
        n.message=message;
        n.createdAt=now();
        db.insert(n);
    }

    private Set<Long> occupied(long session) {
        return new HashSet<>(db.list(Long.class,"select r.seat.id from ReservationSeat r where r.session.id=?1 and r.releasedAt is null",session));
    }

    private ShowSession lockSession(long id) {
        var initial=require(db.find(ShowSession.class,id),"Session");
        db.lock(Event.class,initial.event.id);
        var session=require(db.lock(ShowSession.class,id),"Session");
        db.lock(Venue.class,session.venue.id);
        return session;
    }

    private ShowSession bookable(ShowSession s,boolean hide) {
        if (s.event.status!=EventStatus.PUBLISHED || s.venue.status!=VenueStatus.ACTIVE
            || s.status!=SessionStatus.SCHEDULED || !s.startsAt.isAfter(now())) {
            if (hide) throw missing("Session");
            throw conflict("This session is no longer available for booking");
        }
        return s;
    }

    private void authorize(User user,Reservation r) {
        if (user.role==Role.ADMIN || r.customer.id.equals(user.id)
            || (user.role==Role.ORGANIZER && r.session.event.organizer.id.equals(user.id))) return;
        throw forbidden();
    }

    private BookingView view(Reservation r) {
        var tickets=tickets(r);
        return new BookingView(r.id,r.customer.id,r.customer.name,Views.session(r.session),r.status,r.total,r.createdAt,
            tickets.stream().map(t->Views.label(t.reservationSeat.seat)).toList(),tickets.stream().map(t->t.code).toList());
    }
    private List<Ticket> tickets(Reservation r) {
        return db.list(Ticket.class,"from Ticket t where t.reservationSeat.reservation.id=?1 order by t.id",r.id);
    }
    private Ticket ticketByCode(String code) {
        return db.list(Ticket.class,"from Ticket t where t.code=?1",code).stream().findFirst()
            .orElseThrow(()->missing("Ticket"));
    }
    private static NotificationView notificationView(Notification n) {
        return new NotificationView(n.id,n.message,n.createdAt,n.readAt);
    }
    private static BigDecimal price(ShowSession s,Seat seat) {
        if (seat.priceOverride!=null) return seat.priceOverride;
        return switch(seat.category) {
            case STANDARD -> s.standard;
            case PREMIUM -> s.premium;
            case VIP -> s.vip;
        };
    }
    private static String qr(String code) {
        try {
            var out=new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(new QRCodeWriter().encode(code,BarcodeFormat.QR_CODE,240,240),"PNG",out);
            return "data:image/png;base64,"+Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) { throw new IllegalStateException("Unable to generate ticket QR code",e); }
    }
    private LocalDateTime now() { return LocalDateTime.now(zone); }
}
