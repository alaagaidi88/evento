import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { ArrowRight, CalendarDays, Drama, Film, Landmark, MapPin, Menu, Music2, Search, Ticket, UsersRound, X } from 'lucide-react';
import { label, money, when } from './api';
import { useUser } from './state';

export const categories = ['CONCERT', 'THEATRE', 'CINEMA', 'OPERA', 'CONFERENCE', 'OTHER'];
export const venueTypes = ['CINEMA', 'THEATRE', 'OPERA', 'CONCERT_HALL', 'CONFERENCE_HALL', 'OTHER'];
export const categoryIcons = { CONCERT: Music2, THEATRE: Drama, CINEMA: Film, OPERA: Landmark, CONFERENCE: UsersRound, OTHER: Ticket };

export function Brand() {
  return <Link to="/" className="brand" aria-label="EVENTO home"><span className="brandMark"><Drama size={22} strokeWidth={1.5} /></span>EVENTO</Link>;
}

export function Navbar() {
  const [open, setOpen] = useState(false);
  const { user, logout } = useUser();
  const navigate = useNavigate();
  const close = () => setOpen(false);
  return <header className="top"><div className="wrap nav">
    <Brand />
    <button aria-label={open ? 'Close menu' : 'Open menu'} aria-expanded={open} className="menuToggle" onClick={() => setOpen(!open)}>{open ? <X /> : <Menu />}</button>
    <nav className={open ? 'navLinks isOpen' : 'navLinks'} aria-label="Main navigation">
      <NavLink to="/" end onClick={close}>Home</NavLink><NavLink to="/events" onClick={close}>Explore events</NavLink><NavLink to="/venues" onClick={close}>Venues</NavLink>
      {user ? <><NavLink to="/dashboard" onClick={close}>Dashboard</NavLink><button className="button outline compact" onClick={async () => { close(); try { await logout(); } finally { navigate('/'); } }}>Sign out</button></>
        : <NavLink className="button outline compact" to="/login" onClick={close}>Sign in <ArrowRight size={15} /></NavLink>}
    </nav>
  </div></header>;
}

export function Footer() {
  return <footer><div className="wrap footerInner"><div><Brand /><p>The Art of Experiencing Events</p></div><nav aria-label="Footer"><Link to="/events">Explore events</Link><Link to="/venues">Find a venue</Link><Link to="/verify">Verify ticket</Link><Link to="/dashboard">My account</Link></nav><span>© {new Date().getFullYear()} EVENTO</span></div></footer>;
}

export function Photo({ src, alt = '', className = '', eager = false }) {
  const [failed, setFailed] = useState(false);
  useEffect(() => { setFailed(false); }, [src]);
  return src && !failed ? <img className={className} src={src} alt={alt} loading={eager ? 'eager' : 'lazy'} onError={() => setFailed(true)} />
    : <div className={className + ' photoFallback'} aria-hidden="true"><Drama size={42} strokeWidth={1} /></div>;
}

export function EventCard({ event, session }) {
  return <Link className="eventCard" to={'/events/' + event.id}>
    <div className="cardImage"><Photo src={event.posterUrl} /><span className="imageTag">{label(event.category)}</span></div>
    <div className="cardBody">
      <h3>{event.title}</h3>
      {session ? <div className="eventMeta"><span><CalendarDays size={15} />{when(session.startsAt)}</span><span><MapPin size={15} />{session.venue}</span></div>
        : <p className="clamp">{event.description}</p>}
      <div className="cardAction"><span>{session ? 'From ' + money(Math.min(session.standard, session.premium, session.vip)) : 'Event details'}</span><ArrowRight size={17} /></div>
    </div>
  </Link>;
}

export function VenueCard({ venue }) {
  return <Link className="venueCard" to={'/venues/' + venue.id}>
    <Photo src={venue.imageUrl} />
    <div className="venueCaption"><div className="eyebrow">{label(venue.type)}</div><h3>{venue.name}</h3><span><MapPin size={15} />{venue.address}</span></div><ArrowRight className="venueArrow" size={19} />
  </Link>;
}

export function Result({ state, children, empty = false, emptyText = 'Nothing to display yet.' }) {
  if (state.loading) return <div className="state" role="status"><span className="spinner" />Loading…</div>;
  if (state.error) return <div className="state" role="alert"><p>{state.error}</p><button className="button outline" onClick={state.reload}>Try again</button></div>;
  if (empty) return <div className="state">{emptyText}</div>;
  return children(state.data);
}

export function Heading({ eyebrow, title, action, children }) {
  return <div className="sectionHeading"><div>{eyebrow && <div className="eyebrow">{eyebrow}</div>}<h2>{title}</h2>{children && <p>{children}</p>}</div>{action}</div>;
}

export function SearchInput({ value, onChange, placeholder = 'Search events' }) {
  return <label className="searchInput"><Search size={19} aria-hidden="true" /><span className="sr-only">{placeholder}</span>
    <input value={value} onChange={onChange} placeholder={placeholder} maxLength={150} /></label>;
}

export function Pager({ page, setPage, count, size }) {
  if (!page && count < size) return null;
  return <nav className="pager" aria-label="Results pages">
    <button className="button outline compact" disabled={!page} onClick={() => setPage(page - 1)}>Previous</button>
    <span>Page {page + 1}</span>
    <button className="button outline compact" disabled={count < size} onClick={() => setPage(page + 1)}>Next</button>
  </nav>;
}

export function Modal({ title, onClose, children }) {
  const ref = useRef(null);
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => { dialog.close(); };
  }, []);
  return <dialog ref={ref} onCancel={event => { event.preventDefault(); onClose(); }} aria-labelledby="modal-title">
    <div className="modalHeading"><h2 id="modal-title">{title}</h2><button className="iconButton" onClick={onClose} aria-label="Close"><X size={23} /></button></div>
    {children}
  </dialog>;
}

export function DataTable({ columns, rows }) {
  if (!rows.length) return <p className="state">No records found.</p>;
  return <div className="tableWrap"><table><thead><tr>{columns.map(column => <th scope="col" key={column.label}>{column.label}</th>)}</tr></thead>
    <tbody>{rows.map(row => <tr key={row.id}>{columns.map(column => <td key={column.label}>{column.render(row)}</td>)}</tr>)}</tbody></table></div>;
}
