package com.evento.service;

import com.evento.dto.Api.*;
import com.evento.model.User;
import com.evento.model.Types.Role;
import com.evento.repository.EventoRepository;
import com.evento.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.evento.exception.Problem.*;

@Service
@Transactional
public class Accounts {
    private final EventoRepository db;
    private final UserRepository users;
    private final ObjectProvider<PasswordEncoder> encoder;
    public Accounts(EventoRepository db, UserRepository users, ObjectProvider<PasswordEncoder> encoder) {
        this.db = db;
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional(readOnly=true)
    public User credentials(String email) {
        return users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    public User create(Registration input, Role role) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw invalid("The password must be at most 72 UTF-8 bytes");
        var user = new User();
        user.name = input.name().strip();
        user.email = input.email().strip().toLowerCase(Locale.ROOT);
        user.passwordHash = encoder.getObject().encode(input.password());
        user.role = role;
        return db.insert(user);
    }

    public UserView register(Registration input) { return view(create(input, Role.CUSTOMER)); }
    public UserView profile(String email) { return view(credentials(email)); }
    public UserView update(String email, Profile input) {
        var user = credentials(email);
        user.name = input.name().strip();
        return view(user);
    }
    public List<UserView> list(int page, int size) {
        return db.page(User.class,"from User u order by u.id desc",page,size).stream().map(Accounts::view).toList();
    }
    @Transactional(readOnly=true)
    public UserView details(long id) {
        return users.findById(id).map(Accounts::view).orElseThrow(() -> missing("User"));
    }
    public void delete(String actor,long id) {
        var user=db.lock(User.class,id);
        if (user==null) throw missing("User");
        if (user.email.equals(actor)) throw invalid("You cannot delete your own account");
        if (db.scalar(Long.class,"select count(e) from Event e where e.organizer.id=?1",id)>0
            || db.scalar(Long.class,"select count(r) from Reservation r where r.customer.id=?1",id)>0)
            throw conflict("This user has event or reservation history");
        db.list(com.evento.model.Notification.class,"from Notification n where n.user.id=?1",id).forEach(db::delete);
        db.delete(user);
        db.flush();
    }
    public UserView role(String actor, long id, RoleChange input) {
        var user = db.lock(User.class,id);
        if (user == null) throw missing("User");
        if (user.email.equals(actor)) throw invalid("You cannot change your own role");
        if (user.role != Role.CUSTOMER && input.role() == Role.CUSTOMER
            && db.scalar(Long.class,"select count(e) from Event e where e.organizer.id=?1", id) > 0)
            throw conflict("An account that owns events must retain a staff role");
        user.role = input.role();
        return view(user);
    }
    public static UserView view(User user) { return new UserView(user.id,user.name,user.email,user.role); }
}
