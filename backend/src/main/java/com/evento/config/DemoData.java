package com.evento.config;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
import com.evento.repository.EventoRepository;
import com.evento.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;

@Component
@Order(0)
@ConditionalOnProperty(name="evento.seed",havingValue="true")
public class DemoData implements ApplicationRunner {
    private static final String ORGANIZER="organizer@evento.test";
    private static final String CUSTOMER="customer@evento.test";
    private final Accounts accounts;
    private final Catalog catalog;
    private final Bookings bookings;
    private final EventoRepository db;
    private final ZoneId zone;

    public DemoData(Accounts accounts,Catalog catalog,Bookings bookings,EventoRepository db,@Value("${evento.zone}") String zone) {
        this.accounts=accounts;
        this.catalog=catalog;
        this.bookings=bookings;
        this.db=db;
        this.zone=ZoneId.of(zone);
    }

    @Override @Transactional(isolation=Isolation.READ_COMMITTED)
    public void run(ApplicationArguments args) {
        if (db.scalar(Long.class,"select count(u) from User u")!=0) return;
        accounts.create(new Registration("EVENTO Administrator","admin@evento.test","AdminDemo!2026"),Role.ADMIN);
        accounts.create(new Registration("Leila Mansour",ORGANIZER,"OrganizerDemo!2026"),Role.ORGANIZER);
        accounts.create(new Registration("Maya Salem",CUSTOMER,"CustomerDemo!2026"),Role.CUSTOMER);

        var opera=venue("The Royal Opera",VenueType.OPERA,"Avenue Habib Bourguiba, Tunis",
            "Gilded balconies, velvet boxes and a stage built for the human voice.","opera.jpg","orchestra pit, lighting, sound",1800);
        var hall=venue("The Ivory Hall",VenueType.CONCERT_HALL,"Cité de la Culture, Tunis",
            "A contemporary concert hall with intimate acoustics and a warm, sweeping auditorium.","hall.jpg","piano, lighting, sound",1250);
        var cinema=venue("Le Majestic",VenueType.CINEMA,"Rue de Marseille, Tunis",
            "An independent screening room for restorations, premieres and late-night cinema.","cinema.jpg","projector, surround sound",700);
        var theatre=venue("The Velvet Theatre",VenueType.THEATRE,"Avenue de Paris, Tunis",
            "A warm proscenium theatre for contemporary productions and classics alike.","theatre.jpg","lighting, sound, dressing rooms",950);

        var swan=event("Swan Lake",EventCategory.OPERA,125,"ballet.jpg",
            "An evening of moonlit choreography and Tchaikovsky's enduring score. The national company brings this timeless ballet to the Royal Opera.");
        var strings=event("An Evening of Strings",EventCategory.CONCERT,100,"strings.jpg",
            "A chamber programme of Vivaldi, Piazzolla and contemporary Tunisian compositions, performed by the Ivory Quartet.");
        var film=event("Cinema After Dark",EventCategory.CINEMA,110,"cinema.jpg",
            "Settle into the Majestic for a restored classic, followed by a conversation with the evening's curator.");
        var play=event("The Last Curtain",EventCategory.THEATRE,95,"theatre.jpg",
            "A new production about the private lives that unfold in the wings of a theatre on its final night.");
        var recital=event("Nocturnes by Candlelight",EventCategory.CONCERT,80,"hall.jpg",
            "An intimate solo recital tracing the nocturne from Chopin to the present.");
        var festival=event("Voices of the Medina",EventCategory.OPERA,90,"opera.jpg",
            "An evening of song that pairs classical repertoire with melodies from the old city.");

        var first=session(swan,opera,6,55);
        session(swan,opera,13,60);
        session(strings,hall,8,40);
        session(film,cinema,10,18);
        session(play,theatre,15,30);
        session(recital,hall,18,35);
        session(festival,opera,22,48);
        for (var e : List.of(swan,strings,film,play,recital,festival))
            catalog.eventState(ORGANIZER,e.id(),new EventState(EventStatus.PUBLISHED));

        db.flush();
        var seats=bookings.availability(first.id());
        bookings.create(CUSTOMER,new BookingInput(first.id(),List.of(seats.get(3).id(),seats.get(4).id())));
    }

    private VenueView venue(String name,VenueType type,String address,String description,String image,String equipment,int price) {
        var venue=catalog.saveVenue(null,new VenueInput(name,type,address,description,80,VenueStatus.ACTIVE,
            "/images/"+image,equipment,BigDecimal.valueOf(price)));
        for (int row=0; row<8; row++) {
            var category=row<2?SeatCategory.VIP:row<4?SeatCategory.PREMIUM:SeatCategory.STANDARD;
            for (int seat=1; seat<=10; seat++)
                catalog.saveSeat(null,new SeatInput(venue.id(),String.valueOf((char)('A'+row)),seat,category,null));
        }
        return venue;
    }
    private EventView event(String title,EventCategory type,int duration,String image,String description) {
        return catalog.saveEvent(ORGANIZER,null,new EventInput(title,description,type,duration,"/images/"+image));
    }
    private SessionView session(EventView event,VenueView venue,int days,int price) {
        var start=LocalDate.now(zone).plusDays(days).atTime(19,30);
        return catalog.saveSession(ORGANIZER,null,new SessionInput(event.id(),venue.id(),start,start.plusMinutes(event.duration()),
            SessionStatus.SCHEDULED,BigDecimal.valueOf(price),BigDecimal.valueOf(price+20),BigDecimal.valueOf(price+45)));
    }
}
