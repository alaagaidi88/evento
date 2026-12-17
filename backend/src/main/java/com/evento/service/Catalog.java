package com.evento.service;

import com.evento.dto.Api.*;
import com.evento.model.*;
import com.evento.model.Types.*;
import com.evento.repository.EventoRepository;
import java.net.URI;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.evento.exception.Problem.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class Catalog {
    private final EventoRepository db;
    private final Accounts accounts;
    private final Bookings bookings;
    private final ZoneId zone;

    public Catalog(EventoRepository db, Accounts accounts, Bookings bookings, @Value("${evento.zone}") String zone) {
        this.db = db;
        this.accounts = accounts;
        this.bookings = bookings;
        this.zone = ZoneId.of(zone);
    }

    @Transactional(readOnly=true)
    public List<VenueView> venues(String q, VenueType type, boolean manage, int page, int size) {
        return db.page(Venue.class,"from Venue v where (?1=true or v.status='ACTIVE') and "
            + "(?2 is null or v.type=?2) and lower(concat(v.name,' ',v.address)) like ?3 order by v.name,v.id",
            page,size,manage,type,pattern(q)).stream().map(Views::venue).toList();
    }
    @Transactional(readOnly=true)
    public VenueView venue(long id, boolean manage) {
        var v = venueEntity(id,false);
        if (!manage && v.status != VenueStatus.ACTIVE) throw missing("Venue");
        return Views.venue(v);
    }
    public VenueView saveVenue(Long id, VenueInput input) {
        var venue = id == null ? new Venue() : venueEntity(id,true);
        if (id != null && count("select count(s) from Seat s where s.venue.id=?1",id) > input.capacity())
            throw conflict("Capacity cannot be smaller than the seating inventory");
        if (id != null && input.status() == VenueStatus.INACTIVE
            && count("select count(s) from ShowSession s where s.venue.id=?1 and s.status='SCHEDULED' and s.endsAt>?2",id,now()) > 0)
            throw conflict("Cancel or reschedule upcoming sessions before deactivating the venue");
        venue.name=input.name().strip();
        venue.type=input.type();
        venue.address=input.address().strip();
        venue.description=input.description().strip();
        venue.capacity=input.capacity();
        venue.status=input.status();
        venue.imageUrl=image(input.imageUrl());
        venue.equipment=input.equipment().strip();
        venue.hirePrice=input.hirePrice();
        return Views.venue(id == null ? db.insert(venue) : venue);
    }
    public void deleteVenue(long id) {
        var venue = venueEntity(id,true);
        if (count("select count(s) from ShowSession s where s.venue.id=?1",id)>0)
            throw conflict("This venue has session history");
        db.list(Seat.class,"from Seat s where s.venue.id=?1",id).forEach(db::delete);
        db.delete(venue);
    }
    @Transactional(readOnly=true)
    public List<SeatView> seats(long venueId) {
        venueEntity(venueId,false);
        return db.list(Seat.class,"from Seat s where s.venue.id=?1 order by s.rowLabel,s.seatNumber",venueId)
            .stream().map(s -> Views.seat(s,null,true)).toList();
    }
    @Transactional(readOnly=true)
    public SeatView seat(long id) {
        return Views.seat(require(db.find(Seat.class,id),"Seat"),null,true);
    }
    public SeatView saveSeat(Long id, SeatInput input) {
        var venue = venueEntity(input.venueId(),true);
        var seat = id==null ? new Seat() : require(db.find(Seat.class,id),"Seat");
        if (id!=null && !seat.venue.id.equals(venue.id)) throw invalid("A seat cannot be moved to another venue");
        if (id==null && count("select count(s) from Seat s where s.venue.id=?1",venue.id)>=venue.capacity)
            throw conflict("The venue has reached its seat capacity");
        if (id!=null && count("select count(rs) from ReservationSeat rs where rs.seat.id=?1",id)>0)
            throw conflict("A seat with reservation history cannot be edited");
        seat.venue=venue;
        seat.rowLabel=input.rowLabel().toUpperCase(Locale.ROOT);
        seat.seatNumber=input.seatNumber();
        seat.category=input.category();
        seat.priceOverride=input.priceOverride();
        return Views.seat(id==null ? db.insert(seat):seat,null,true);
    }
    public void deleteSeat(long id) {
        var seat=require(db.find(Seat.class,id),"Seat");
        venueEntity(seat.venue.id,true);
        db.delete(seat);
        db.flush();
    }
    @Transactional(readOnly=true)
    public List<EventView> events(String email, boolean manage, String q, EventCategory category, LocalDate date,
        String sort, boolean upcoming, int page, int size) {
        User actor=manage ? staff(email):null;
        Long owner=actor!=null && actor.role==Role.ORGANIZER ? actor.id:null;
        String upcomingSession="from ShowSession s where s.event=e and s.status='SCHEDULED' "
            + "and s.venue.status='ACTIVE' and s.startsAt>?7";
        String order=switch(sort) {
            case "title" -> "e.title,e.id";
            case "soonest" -> "case when exists (select s.id "+upcomingSession+") then 0 else 1 end,"
                + "(select min(s.startsAt) "+upcomingSession+"),e.id";
            case "newest" -> "e.id desc";
            default -> throw invalid("Sort must be soonest, newest or title");
        };
        var params = new ArrayList<>(Arrays.asList(manage,owner,category,pattern(q),
            date==null? null:date.atStartOfDay(),date==null? null:date.plusDays(1).atStartOfDay()));
        if (upcoming || sort.equals("soonest")) params.add(now());
        String upcomingFilter=upcoming ? "and exists (select s.id "+upcomingSession+") " : "";
        return db.page(Event.class,"from Event e where (?1=true or e.status='PUBLISHED') and "
            + "(?2 is null or e.organizer.id=?2) and (?3 is null or e.category=?3) and lower(concat(e.title,' ',e.description)) like ?4 and "
            + "(?5 is null or exists (select s.id from ShowSession s where s.event=e and s.status='SCHEDULED' and s.startsAt>=?5 and s.startsAt<?6)) "
            + upcomingFilter+"order by "+order,page,size,params.toArray()).stream().map(Views::event).toList();
    }
    @Transactional(readOnly=true)
    public EventView event(String email,long id) {
        var event=eventEntity(id,false);
        if (event.status!=EventStatus.PUBLISHED && !canManage(email,event)) throw missing("Event");
        return Views.event(event);
    }
    public EventView saveEvent(String email, Long id, EventInput input) {
        var event=id==null ? new Event():eventEntity(id,true);
        if (id==null) {
            event.organizer=staff(email);
            event.status=EventStatus.DRAFT;
        } else {
            owner(email,event);
            if (event.status==EventStatus.CANCELLED || event.status==EventStatus.COMPLETED)
                throw conflict("This event is closed");
        }
        event.title=input.title().strip();
        event.description=input.description().strip();
        event.category=input.category();
        event.duration=input.duration();
        event.posterUrl=image(input.posterUrl());
        return Views.event(id==null ? db.insert(event):event);
    }
    public EventView eventState(String email,long id,EventState input) {
        var e=eventEntity(id,true);
        owner(email,e);
        if (e.status==input.status()) return Views.event(e);
        if (e.status==EventStatus.CANCELLED || e.status==EventStatus.COMPLETED)
            throw conflict("This event is closed");
        switch (input.status()) {
            case DRAFT -> throw invalid("Only newly created events can be drafts");
            case PUBLISHED -> {
                if (count("select count(s) from ShowSession s where s.event.id=?1 and s.status='SCHEDULED' and s.startsAt>?2",id,now())==0)
                    throw conflict("Schedule a future session before publishing");
            }
            case CANCELLED -> {
                if (count("select count(s) from ShowSession s where s.event.id=?1 and s.status<>'CANCELLED' and s.startsAt<=?2",id,now())>0)
                    throw conflict("An event with started sessions cannot be cancelled. Cancel individual future sessions.");
                for (var s : db.list(ShowSession.class,"from ShowSession s where s.event.id=?1",id)) {
                    s.status=SessionStatus.CANCELLED;
                    bookings.cancelForSession(s,"Event cancelled: "+e.title);
                }
            }
            case COMPLETED -> {
                if (e.status!=EventStatus.PUBLISHED || count("select count(s) from ShowSession s where s.event.id=?1 and s.status<>'CANCELLED' and s.endsAt>?2",id,now())>0)
                    throw conflict("Complete the event after all active sessions end");
            }
        }
        e.status=input.status();
        return Views.event(e);
    }
    public void deleteEvent(String email,long id) {
        var e=eventEntity(id,true);
        owner(email,e);
        if (e.status!=EventStatus.DRAFT) throw conflict("Only drafts can be deleted");
        db.list(ShowSession.class,"from ShowSession s where s.event.id=?1",id).forEach(db::delete);
        db.delete(e);
    }
    @Transactional(readOnly=true)
    public List<SessionView> sessions(String email, boolean manage, Long eventId, Long venueId, int page,int size) {
        var actor=manage?staff(email):null;
        Long owner=actor!=null && actor.role==Role.ORGANIZER?actor.id:null;
        return db.page(ShowSession.class,"from ShowSession s where (?1=true or (s.event.status='PUBLISHED' and s.status='SCHEDULED' "
            + "and s.startsAt>?5 and s.venue.status='ACTIVE')) and (?2 is null or s.event.organizer.id=?2) "
            + "and (?3 is null or s.event.id=?3) and (?4 is null or s.venue.id=?4) order by s.startsAt,s.id",
            page,size,manage,owner,eventId,venueId,now()).stream().map(Views::session).toList();
    }
    @Transactional(readOnly=true)
    public SessionView session(String email,long id) {
        var s=require(db.find(ShowSession.class,id),"Session");
        if ((s.event.status!=EventStatus.PUBLISHED || s.status!=SessionStatus.SCHEDULED || !s.startsAt.isAfter(now())
            || s.venue.status!=VenueStatus.ACTIVE) && !canManage(email,s.event)) throw missing("Session");
        return Views.session(s);
    }
    public SessionView saveSession(String email,Long id,SessionInput in) {
        var e=eventEntity(in.eventId(),true);
        owner(email,e);
        if (e.status==EventStatus.CANCELLED || e.status==EventStatus.COMPLETED) throw conflict("This event is closed");
        var v=venueEntity(in.venueId(),true);
        var s=id==null?new ShowSession():require(db.lock(ShowSession.class,id),"Session");
        if (id!=null && !s.event.id.equals(e.id)) throw invalid("A session cannot be moved to another event");
        if (id==null && in.status()!=SessionStatus.SCHEDULED) throw invalid("New sessions must be scheduled");
        if (id!=null && s.status!=SessionStatus.SCHEDULED) throw conflict("This session is closed");
        if (in.status()==SessionStatus.COMPLETED || in.status()==SessionStatus.CANCELLED) {
            boolean complete=in.status()==SessionStatus.COMPLETED;
            if (complete ? s.endsAt.isAfter(now()) : !s.startsAt.isAfter(now()))
                throw conflict(complete?"The session has not ended":"The session has already started");
            s.status=in.status();
            if (!complete) bookings.cancelForSession(s,"Session cancelled: "+e.title);
            return Views.session(s);
        }
        if (id!=null && (!s.startsAt.isAfter(now()) || count("select count(r) from Reservation r where r.session.id=?1",id)>0))
            throw conflict("A started session or session with reservation history cannot be rescheduled");
        if (v.status!=VenueStatus.ACTIVE) throw conflict("This venue is inactive");
        if (!in.startsAt().isAfter(now()) || !in.endsAt().isAfter(in.startsAt()))
            throw invalid("Provide a future start time and an end time after it");
        if (count("select count(s) from ShowSession s where s.venue.id=?1 and s.status<>'CANCELLED' "
            + "and s.startsAt<?2 and s.endsAt>?3 and s.id<>?4",v.id,in.endsAt(),in.startsAt(),id==null?0L:id)>0)
            throw conflict("This venue already has an overlapping session");
        s.event=e;
        s.venue=v;
        s.startsAt=in.startsAt();
        s.endsAt=in.endsAt();
        s.status=in.status();
        s.standard=in.standard();
        s.premium=in.premium();
        s.vip=in.vip();
        return Views.session(id==null?db.insert(s):s);
    }
    public void deleteSession(String email,long id) {
        var existing=require(db.find(ShowSession.class,id),"Session");
        var e=eventEntity(existing.event.id,true);
        owner(email,e);
        var s=require(db.lock(ShowSession.class,id),"Session");
        if (count("select count(r) from Reservation r where r.session.id=?1",id)>0)
            throw conflict("Cancel this session to preserve its reservation history");
        if (!s.startsAt.isAfter(now()) && s.status!=SessionStatus.CANCELLED)
            throw conflict("Started sessions cannot be deleted");
        db.delete(s);
    }
    @Transactional(readOnly=true)
    public List<Recommendation> recommend(int audience,EventCategory category,LocalDate date,java.math.BigDecimal budget,String equipment) {
        if (date.isBefore(now().toLocalDate())) throw invalid("The preferred date must be today or later");
        var expected = switch(category) {
            case CONCERT -> VenueType.CONCERT_HALL;
            case CONFERENCE -> VenueType.CONFERENCE_HALL;
            case CINEMA -> VenueType.CINEMA;
            case THEATRE -> VenueType.THEATRE;
            case OPERA -> VenueType.OPERA;
            case OTHER -> VenueType.OTHER;
        };
        var required=equipment.toLowerCase(Locale.ROOT).lines().flatMap(line->Arrays.stream(line.split(",")))
            .map(String::strip).filter(s->!s.isEmpty()).distinct().toList();
        return db.list(Venue.class,"from Venue v where v.status='ACTIVE' and v.capacity>=?1 and v.hirePrice<=?2 and "
            + "not exists (select s.id from ShowSession s where s.venue=v and s.status<>'CANCELLED' and s.startsAt<?3 and s.endsAt>?4)",
            audience,budget,date.plusDays(1).atStartOfDay(),date.atStartOfDay()).stream()
            .filter(v->Arrays.stream(v.equipment.toLowerCase(Locale.ROOT).split(",")).map(String::strip).toList().containsAll(required))
            .map(v-> {
                boolean matched=v.type==expected;
                int score=(matched?50:0)+Math.round(35f*audience/v.capacity)+15;
                var reasons=new ArrayList<>(List.of(v.capacity+" seats for "+audience+" guests",
                    "No sessions on "+date,"Hire price "+v.hirePrice+" is within budget"));
                if (matched) reasons.add("Venue type matches the event category");
                if (!required.isEmpty()) reasons.add("Includes "+String.join(", ",required));
                return new Recommendation(Views.venue(v),score,reasons);
            }).sorted(Comparator.comparingInt(Recommendation::score).reversed().thenComparing(r->r.venue().name())).toList();
    }

    private User staff(String email) {
        if (email==null) throw forbidden();
        var actor=accounts.credentials(email);
        if (actor.role==Role.CUSTOMER) throw forbidden();
        return actor;
    }
    private boolean canManage(String email, Event event) {
        if (email==null) return false;
        var actor=accounts.credentials(email);
        return actor.role==Role.ADMIN || (actor.role==Role.ORGANIZER && actor.id.equals(event.organizer.id));
    }
    private void owner(String email,Event e) { if (!canManage(email,e)) throw forbidden(); }
    private Venue venueEntity(long id,boolean lock) { return require(lock?db.lock(Venue.class,id):db.find(Venue.class,id),"Venue"); }
    private Event eventEntity(long id,boolean lock) { return require(lock?db.lock(Event.class,id):db.find(Event.class,id),"Event"); }
    private long count(String jpql,Object... params) { return db.scalar(Long.class,jpql,params); }
    private LocalDateTime now() { return LocalDateTime.now(zone); }
    static <T> T require(T value,String type) { if (value==null) throw missing(type); return value; }
    private static String pattern(String text) { return "%"+text.strip().toLowerCase(Locale.ROOT)+"%"; }

    private static String image(String value) {
        if (value.isBlank()) return "";
        if (value.matches("/images/[a-zA-Z0-9_.-]+")) return value;
        try {
            var url=URI.create(value);
            if ("https".equals(url.getScheme()) && url.getHost()!=null && url.getUserInfo()==null) return value;
        } catch (IllegalArgumentException e) { throw invalid("Enter a valid HTTPS image URL"); }
        throw invalid("Enter a valid HTTPS image URL");
    }
}
