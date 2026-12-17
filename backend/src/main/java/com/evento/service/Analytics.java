package com.evento.service;

import com.evento.dto.Api.*;
import com.evento.model.Event;
import com.evento.model.Types.Role;
import com.evento.repository.EventoRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class Analytics {
    private final EventoRepository db;
    private final Accounts accounts;
    private final String currency;
    private final ZoneId zone;
    public Analytics(EventoRepository db,Accounts accounts,@Value("${evento.currency}") String currency,
        @Value("${evento.zone}") String zone) {
        this.db=db;
        this.accounts=accounts;
        this.currency=currency;
        this.zone=ZoneId.of(zone);
    }
    public List<PopularEvent> popular(Long owner,boolean publicOnly) {
        return db.page(Object[].class,"select e.id,count(rs.id) from Event e left join ShowSession s on s.event=e "
            + "left join ReservationSeat rs on rs.session=s and rs.releasedAt is null "
            + "where (?1=false or e.status='PUBLISHED') and (?2 is null or e.organizer.id=?2) "
            + "group by e.id order by count(rs.id) desc,e.id desc",0,6,publicOnly,owner).stream()
            .map(row->new PopularEvent(Views.event(db.find(Event.class,(Long)row[0])),(Long)row[1])).toList();
    }
    public Statistics statistics(String email) {
        var actor=accounts.credentials(email);
        boolean admin=actor.role==Role.ADMIN;
        Long owner=admin?null:actor.id;
        String filter="(?1 is null or r.session.event.organizer.id=?1)";
        var occupancy=db.list(Object[].class,"select s.venue.id,s.venue.name,count(rs.id),count(distinct s.id) "
            + "from ShowSession s left join ReservationSeat rs on rs.session=s and rs.releasedAt is null "
            + "where s.status<>'CANCELLED' and (?1 is null or s.event.organizer.id=?1) group by s.venue.id,s.venue.name order by s.venue.name",(Object)owner)
            .stream().map(row-> {
                long booked=(Long)row[2];
                long capacity=count("select count(s) from Seat s where s.venue.id=?1",row[0])*(Long)row[3];
                return new Occupancy((String)row[1],booked,capacity,capacity==0?0:100d*booked/capacity);
            }).toList();
        return new Statistics(admin?count("select count(u) from User u"):0,admin?count("select count(v) from Venue v"):0,
            count("select count(e) from Event e where (?1 is null or e.organizer.id=?1)",(Object)owner),
            count("select count(r) from Reservation r where "+filter,(Object)owner),
            db.scalar(BigDecimal.class,"select coalesce(sum(r.total),0) from Reservation r where "+filter+" and r.status='CONFIRMED'",(Object)owner),
            count("select count(s) from ShowSession s where s.status='SCHEDULED' and (?1 is null or s.event.organizer.id=?1) and s.startsAt>?2",
                owner,LocalDateTime.now(zone)),popular(owner,false),occupancy,currency,zone.toString());
    }
    private long count(String jpql,Object... params) { return db.scalar(Long.class,jpql,params); }
}
