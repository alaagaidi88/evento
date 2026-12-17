import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CheckCircle2, Printer, Ticket } from 'lucide-react';
import { api, get, label, money, problem, when, zone } from './api';
import { Heading, Modal, Result } from './components';
import { useLoad, useToast, useUser } from './state';

export function SeatMap({ seats, selected, toggle }) {
  const rows = new Map();
  for (const seat of seats) {
    if (!rows.has(seat.rowLabel)) rows.set(seat.rowLabel, []);
    rows.get(seat.rowLabel).push(seat);
  }
  return <div>
    <div className="stage">STAGE / SCREEN</div>
    <div className="seatScroll"><div className="seatMatrix">
      {[...rows].map(([row, items]) => <div className="seatRow" key={row}><span className="rowLabel">{row}</span>
        {items.map(seat => <button className={'seat ' + seat.category.toLowerCase() + (selected.includes(seat.id) ? ' selected' : '')}
          type="button" key={seat.id} disabled={!seat.available} aria-pressed={selected.includes(seat.id)}
          aria-label={`Seat ${row}-${seat.seatNumber}, ${label(seat.category)}, ${money(seat.price)}${seat.available ? '' : ', unavailable'}`}
          title={label(seat.category) + ' · ' + money(seat.price)} onClick={() => toggle(seat.id)}>{seat.seatNumber}</button>)}
        <span className="rowLabel">{row}</span>
      </div>)}
    </div></div>
    <div className="legend">{['Standard', 'Premium', 'VIP', 'Selected', 'Unavailable'].map(value => <span key={value}><i className={value.toLowerCase()} />{value}</span>)}</div>
  </div>;
}

function BookingSummary({ session, seats, children }) {
  const total = seats.reduce((sum, seat) => sum + Math.round(Number(seat.price) * 100), 0) / 100;
  return <div className="bookingSummary">
    <h3>{session.event}</h3><p>{session.venue}<br />{when(session.startsAt)}</p>
    {seats.length ? <ul>{seats.map(seat => <li key={seat.id}><span>{seat.rowLabel}-{seat.seatNumber} · {label(seat.category)}</span><strong>{money(seat.price)}</strong></li>)}</ul> : <p>Select available seats on the map.</p>}
    <div className="bookingTotal"><span>Total</span><strong>{money(total)}</strong></div>
    {children}
  </div>;
}

export function Book() {
  const { id } = useParams();
  const { user } = useUser();
  const location = useLocation();
  const navigate = useNavigate();
  const announce = useToast();
  const [selected, setSelected] = useState([]);
  const [review, setReview] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const state = useLoad(async signal => {
    const [session, seats] = await Promise.all([get('/sessions/' + id, null, signal), get('/sessions/' + id + '/availability', null, signal)]);
    return { session, seats };
  }, [id]);
  function toggle(id) {
    if (selected.includes(id)) setSelected(selected.filter(value => value !== id));
    else if (selected.length >= 20) announce('You can reserve up to 20 seats at a time.', true);
    else setSelected([...selected, id]);
  }

  async function confirm(seats) {
    setBusy(true);
    setError('');
    try {
      const { data } = await api.post('/reservations', { sessionId: Number(id), seatIds: seats.map(seat => seat.id) });
      announce('Reservation confirmed.');
      navigate('/booking/' + data.id, { replace: true });
    } catch (error) {
      const message = problem(error);
      if (error.response?.status === 409) {
        setReview(false);
        announce(message, true);
        state.reload();
      } else setError(message);
    } finally { setBusy(false); }
  }
  return <main className="wrap section"><Result state={state}>{({ session, seats }) => {
    const chosen = seats.filter(seat => selected.includes(seat.id) && seat.available);
    return <>
      <Link className="backLink" to={'/events/' + session.eventId}><ArrowLeft size={16} /> {session.event}</Link>
      <Heading eyebrow="TICKETS" title="Choose your seats">{session.venue} · {when(session.startsAt)} · {zone}</Heading>
      <div className="bookingGrid"><div className="seatPanel">
        {seats.length ? <SeatMap seats={seats} selected={chosen.map(seat => seat.id)} toggle={toggle} /> : <p className="state">The seating plan is not open yet.</p>}</div>
        <BookingSummary session={session} seats={chosen}>
          {user?.role === 'CUSTOMER' ? <button className="button burgundy" disabled={!chosen.length} onClick={() => { setError(''); setReview(true); }}>Review booking <ArrowRight size={17} /></button>
            : user ? <p>Use a customer account to reserve seats.</p> : <Link to="/login" state={{ returnTo: location.pathname }} className="button burgundy">Sign in to book <ArrowRight size={17} /></Link>}
        </BookingSummary>
      </div>
      {review && <Modal title="Confirm your reservation" onClose={() => { if (!busy) setReview(false); }}>
        <BookingSummary session={session} seats={chosen}>
          <p>Confirm to issue your digital tickets. This is a simulated booking with no payment.</p>
          {error && <p className="formError" role="alert">{error}</p>}
          <button className="button burgundy" disabled={busy || !chosen.length} onClick={() => confirm(chosen)}>{busy ? 'Confirming…' : 'Confirm reservation'}</button>
        </BookingSummary>
      </Modal>}
    </>;
  }}</Result></main>;
}

export function Confirmation() {
  const { id } = useParams();
  const state = useLoad(signal => get('/reservations/' + id, null, signal), [id]);
  return <main className="wrap section narrow"><Result state={state}>{booking => <div className="confirmation">
    <CheckCircle2 size={44} /><div className="eyebrow">RESERVATION #{booking.id}</div><h1>{booking.status === 'CONFIRMED' ? 'Your seats are reserved' : 'Reservation cancelled'}</h1>
    <h3>{booking.session.event}</h3><p>{booking.session.venue} · {when(booking.session.startsAt)}</p>
    <p>Seats {booking.seats.join(', ')} · {money(booking.total)}</p>
    <div className="ticketLinks">{booking.tickets.map((code, index) => <Link className="button outline" to={'/tickets/' + code} key={code}><Ticket size={17} /> Ticket {index + 1}</Link>)}</div>
    <Link to="/dashboard/reservations" className="textLink">My reservations <ArrowRight size={18} /></Link>
  </div>}</Result></main>;
}

export function TicketCard({ ticket }) {
  return <article className="printTicket">
    <div><div className="eyebrow">EVENTO DIGITAL TICKET</div><h1>{ticket.event}</h1>
      <p>{ticket.venue} · {when(ticket.startsAt)} ({zone})</p>
      <strong>Seat {ticket.seat} · {label(ticket.category)}</strong>
      <p className="ticketCode">{ticket.code}</p><span className="pill">{label(ticket.status)}</span>
    </div><img src={ticket.qrCode} width="150" height="150" alt={'Ticket QR code for seat ' + ticket.seat} />
  </article>;
}

export function TicketPage() {
  const { code } = useParams();
  const state = useLoad(signal => get('/tickets/' + code, null, signal), [code]);
  return <main className="wrap section"><Result state={state}>{ticket => <>
    <div className="ticketToolbar"><Link className="backLink" to="/dashboard/reservations"><ArrowLeft size={16} /> Reservations</Link><button className="button outline" onClick={() => window.print()}><Printer size={18} /> Print ticket</button></div>
    <TicketCard ticket={ticket} />
  </>}</Result></main>;
}

export function VerifyTicket() {
  const [code, setCode] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function verify(event) {
    event.preventDefault();
    setBusy(true); setError(''); setResult(null);
    try { setResult(await get('/tickets/verify/' + encodeURIComponent(code.trim()))); }
    catch (error) { setError(problem(error)); }
    finally { setBusy(false); }
  }
  return <main className="wrap section narrow"><Heading title="Verify a ticket">Enter the code printed on the ticket or returned by its QR code.</Heading>
    <form className="formPanel" onSubmit={verify}><label>Ticket code<input required minLength={36} maxLength={36} value={code} onChange={event => setCode(event.target.value)} /></label>
      <button className="button burgundy" disabled={busy}>{busy ? 'Checking…' : 'Verify ticket'}</button>
      {error && <p className="formError" role="alert">{error}</p>}{result && <p role="status">Ticket status: <strong>{label(result.status)}</strong></p>}
    </form>
  </main>;
}
