import { useState } from 'react';
import { Link, NavLink, Navigate, useParams } from 'react-router-dom';
import { ArrowRight, BarChart3, Bell, CalendarDays, DoorOpen, LayoutDashboard, MapPin, Plus, Ticket, User, Users } from 'lucide-react';
import { all, api, get, label, money, nowLocal, problem, when, zone } from './api';
import { categories, DataTable, Heading, Modal, Result, venueTypes, VenueCard } from './components';
import { useLoad, useToast, useUser } from './state';

const overview = ['Overview', '', LayoutDashboard];
const reservations = ['Reservations', 'reservations', Ticket];
const navigation = {
  ADMIN: [overview, ['Venues', 'venues', MapPin], ['Seats', 'seats', DoorOpen], ['Events', 'events', Ticket],
    ['Sessions', 'sessions', CalendarDays], ['Users', 'users', Users], reservations, ['Analytics', 'analytics', BarChart3]],
  ORGANIZER: [overview, ['My events', 'events', Ticket], ['Create event', 'create-event', Plus], ['Sessions', 'sessions', CalendarDays],
    reservations, ['Statistics', 'analytics', BarChart3], ['Find a venue', 'recommendations', MapPin]],
  CUSTOMER: [overview, reservations, ['My tickets', 'tickets', Ticket], ['Profile', 'profile', User], ['Notifications', 'notifications', Bell]]
};

export function Dashboard() {
  const { section = '' } = useParams();
  const { user } = useUser();
  const links = navigation[user.role];
  const current = links.find(link => link[1] === section);
  if (!current) return <Navigate to="/dashboard" replace />;
  const [title] = current;
  return <main className="dashboard">
    <aside className="sidebar"><div className="eyebrow">{label(user.role)} workspace</div><strong>{user.name}</strong><nav aria-label="Dashboard">
      {links.map(([name, path, Icon]) => <NavLink end key={name} to={'/dashboard' + (path ? '/' + path : '')}><Icon size={18} /> {name}</NavLink>)}
    </nav><Link className="sidebarBrowse" to="/events">Explore events <ArrowRight size={17} /></Link></aside>
    <div className="dashboardBody"><Heading eyebrow="EVENTO DASHBOARD" title={title} />
      {section === '' && (user.role === 'CUSTOMER' ? <CustomerOverview /> : <Analytics role={user.role} />)}
      {section === 'analytics' && <Analytics role={user.role} />}
      {['venues', 'seats', 'events', 'sessions', 'users', 'create-event'].includes(section) && <Management key={section} kind={section === 'create-event' ? 'events' : section} startNew={section === 'create-event'} />}
      {section === 'reservations' && <Reservations role={user.role} />}
      {section === 'tickets' && <CustomerTickets />}
      {section === 'profile' && <Profile />}
      {section === 'notifications' && <Notifications />}
      {section === 'recommendations' && <Recommendations />}
    </div>
  </main>;
}

function Stat({ name, value }) {
  return <div className="stat"><span>{name}</span><strong>{value}</strong></div>;
}

function BarChart({ title, items, format, max }) {
  const scale = max || Math.max(1, ...items.map(item => item.value));
  return <section className="chart"><h3>{title}</h3>{items.length ? items.map(item => <div className="chartRow" key={item.name}>
    <span>{item.name}</span><div className="barTrack" aria-hidden="true"><div style={{ width: Math.min(item.value / scale * 100, 100) + '%' }} /></div><strong>{format(item.value)}</strong>
  </div>) : <p>No activity yet.</p>}</section>;
}

function Analytics({ role }) {
  const state = useLoad(signal => get('/dashboard/statistics', null, signal), [role]);
  return <Result state={state}>{stats => <>
    <div className="statGrid">
      {role === 'ADMIN' && <><Stat name="Users" value={stats.users} /><Stat name="Venues" value={stats.venues} /></>}
      <Stat name="Events" value={stats.events} /><Stat name="Reservations" value={stats.reservations} />
      <Stat name="Upcoming sessions" value={stats.upcomingSessions} /><Stat name="Estimated revenue" value={money(stats.revenue)} />
    </div>
    <div className="charts">
      <BarChart title="Popular events" items={stats.popular.map(({ event, seatsBooked }) => ({ name: event.title + ' (#' + event.id + ')', value: seatsBooked }))} format={value => value + ' seats'} />
      <BarChart title="Venue occupancy" items={stats.occupancy.map((item, index) => ({ name: item.venue + (stats.occupancy.filter(v => v.venue === item.venue).length > 1 ? ' (' + (index + 1) + ')' : ''), value: item.percent }))} max={100} format={value => value.toFixed(1) + '%'} />
    </div>
    {role === 'ORGANIZER' && <UpcomingStaff />}
  </>}</Result>;
}

function UpcomingStaff() {
  const state = useLoad(() => all('/sessions', { manage: true }), []);
  return <section className="dashBlock"><h3>Upcoming sessions</h3><Result state={state}>{items => <DataTable rows={items.filter(item => item.status === 'SCHEDULED' && item.startsAt > nowLocal()).slice(0, 6)} columns={[
    { label: 'Event', render: row => row.event }, { label: 'Venue', render: row => row.venue }, { label: 'Starts', render: row => when(row.startsAt) }
  ]} />}</Result></section>;
}

function CustomerOverview() {
  const state = useLoad(() => all('/reservations'), []);
  return <Result state={state}>{items => {
    const upcoming = items.filter(item => item.status === 'CONFIRMED' && item.session.startsAt > nowLocal());
    return <><div className="statGrid"><Stat name="Upcoming bookings" value={upcoming.length} /><Stat name="Previous reservations" value={items.length - upcoming.length} /><Stat name="Valid digital tickets" value={items.filter(item => item.status === 'CONFIRMED').reduce((sum, item) => sum + item.tickets.length, 0)} /></div>
      <section className="dashBlock"><Heading title="Your next performances" action={<Link className="textLink" to="/dashboard/reservations">All reservations <ArrowRight size={17} /></Link>} />
        {upcoming.length ? <div className="recordGrid">{upcoming.slice(0, 6).map(booking => <ReservationCard key={booking.id} booking={booking} />)}</div> : <p className="state">Your upcoming bookings will appear here. <Link to="/events" className="textLink">Explore events</Link></p>}</section></>;
  }}</Result>;
}

function ReservationCard({ booking, cancel, showCustomer }) {
  return <article className="record"><div className="recordTop"><span className="eyebrow">BOOKING #{booking.id}</span><span className="pill">{label(booking.status)}</span></div>
    <h3>{booking.session.event}</h3><p>{when(booking.session.startsAt)} · {booking.session.venue}</p>
    {showCustomer && <p>Booked by {booking.customer}</p>}
    <p>{booking.seats.join(', ')} · {money(booking.total)}</p>
    <div className="rowActions"><Link to={'/booking/' + booking.id} className="textLink">View details <ArrowRight size={15} /></Link>
      {cancel && booking.status === 'CONFIRMED' && booking.session.startsAt > nowLocal() && <button className="button outline compact" onClick={() => cancel(booking)}>Cancel</button>}</div>
  </article>;
}

function Reservations({ role }) {
  const state = useLoad(() => all('/reservations'), []);
  const [pending, setPending] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const announce = useToast();
  async function cancel() {
    setBusy(true); setError('');
    try { await api.patch('/reservations/' + pending.id + '/cancel'); setPending(null); state.reload(); announce('Reservation cancelled.'); }
    catch (error) { setError(problem(error)); }
    finally { setBusy(false); }
  }
  return <><Result state={state} empty={!state.data?.length} emptyText="No reservations yet.">{bookings => <div className="recordGrid">
    {bookings.map(booking => <ReservationCard key={booking.id} booking={booking} showCustomer={role !== 'CUSTOMER'}
      cancel={role === 'ORGANIZER' ? null : value => { setError(''); setPending(value); }} />)}
  </div>}</Result>
  {pending && <Modal title="Cancel reservation?" onClose={() => { if (!busy) setPending(null); }}>
    <p>Seats {pending.seats.join(', ')} will be released and the tickets will be invalidated.</p>
    {error && <p className="formError" role="alert">{error}</p>}
    <button className="button burgundy" onClick={cancel} disabled={busy}>{busy ? 'Cancelling…' : 'Cancel reservation'}</button>
  </Modal>}</>;
}

function CustomerTickets() {
  const state = useLoad(() => all('/reservations'), []);
  return <Result state={state} empty={!state.data?.length} emptyText="You have no tickets yet.">{items => <div className="recordGrid">
    {items.flatMap(booking => booking.tickets.map((code, index) => <article className="record" key={code}>
      <span className="pill">{booking.status === 'CONFIRMED' ? 'Valid' : 'Cancelled'}</span><h3>{booking.session.event}</h3>
      <p>{when(booking.session.startsAt)} · Seat {booking.seats[index]}</p><Link className="textLink" to={'/tickets/' + code}>Open ticket <ArrowRight size={16} /></Link>
    </article>))}
  </div>}</Result>;
}

function Profile() {
  const { user, setUser } = useUser();
  const announce = useToast();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function save(event) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      const { data } = await api.put('/auth/me', Object.fromEntries(new FormData(event.currentTarget)));
      setUser(data); announce('Profile saved.');
    } catch (error) { setError(problem(error)); }
    finally { setBusy(false); }
  }
  return <form className="formPanel" onSubmit={save}>
    <label>Name<input name="name" defaultValue={user.name} required maxLength={120} /></label><label>Email<input readOnly value={user.email} /></label>
    {error && <p className="formError" role="alert">{error}</p>}<button className="button burgundy" disabled={busy}>Save profile</button>
  </form>;
}

function Notifications() {
  const state = useLoad(() => all('/notifications'), []);
  const announce = useToast();
  const [busy, setBusy] = useState(null);
  async function read(id) {
    setBusy(id);
    try { await api.patch('/notifications/' + id + '/read'); state.reload(); }
    catch (error) { announce(problem(error), true); }
    finally { setBusy(null); }
  }
  return <Result state={state} empty={!state.data?.length} emptyText="You're all caught up.">{items => <div className="sessionList">
    {items.map(item => <article className="sessionLine" key={item.id}><Bell size={20} /><div><strong>{item.message}</strong><p>{when(item.createdAt)}</p></div>
      {!item.readAt && <button className="button outline compact" onClick={() => read(item.id)} disabled={busy !== null}>Mark as read</button>}</article>)}
  </div>}</Result>;
}

const status = name => row => <span className="pill">{label(row[name])}</span>;
const f = (name, label, type = 'text', extra = {}) => ({ name, label, type, ...extra });
const options = values => values.map(value => [value, label(value)]);
const config = {
  venues: {
    singular: 'venue', fields: [f('name', 'Name', 'text', { maxLength: 150 }), f('type', 'Type', 'select', { options: options(venueTypes) }),
      f('address', 'Address', 'text', { maxLength: 255 }), f('description', 'Description', 'textarea', { maxLength: 4000 }),
      f('capacity', 'Capacity', 'number', { min: 1, max: 100000 }), f('status', 'Status', 'select', { options: options(['ACTIVE', 'INACTIVE']) }),
      f('imageUrl', 'Image URL', 'text', { optional: true, maxLength: 500 }), f('equipment', 'Equipment (comma separated)', 'text', { optional: true, maxLength: 500 }),
      f('hirePrice', 'Hire price', 'number', { min: 0, step: '0.01', max: 9999999999.99 })],
    columns: [{ label: 'Venue', render: row => row.name }, { label: 'Type', render: row => label(row.type) }, { label: 'Capacity', render: row => row.capacity }, { label: 'Status', render: status('status') }]
  },
  seats: {
    singular: 'seat', fields: [f('rowLabel', 'Row', 'text', { maxLength: 12, pattern: '[A-Za-z0-9]{1,12}' }),
      f('seatNumber', 'Number', 'number', { min: 1, max: 100000 }), f('category', 'Category', 'select', { options: options(['STANDARD', 'PREMIUM', 'VIP']) }),
      f('priceOverride', 'Price override', 'number', { step: '0.01', optional: true, min: 0, max: 9999999999.99 })],
    columns: [{ label: 'Seat', render: row => row.rowLabel + '-' + row.seatNumber }, { label: 'Category', render: status('category') },
      { label: 'Price override', render: row => row.priceOverride == null ? '—' : money(row.priceOverride) }]
  },
  events: {
    singular: 'event', fields: [f('title', 'Title', 'text', { maxLength: 180 }), f('description', 'Description', 'textarea', { maxLength: 4000 }),
      f('category', 'Category', 'select', { options: options(categories) }), f('duration', 'Duration (minutes)', 'number', { min: 1, max: 1440 }),
      f('posterUrl', 'Poster URL', 'text', { optional: true, maxLength: 500 })],
    columns: [{ label: 'Event', render: row => row.title }, { label: 'Organizer', render: row => row.organizer },
      { label: 'Category', render: status('category') }, { label: 'Status', render: status('status') }]
  },
  sessions: {
    singular: 'session', fields: [f('eventId', 'Event', 'select', { source: 'events', numeric: true }), f('venueId', 'Venue', 'select', { source: 'venues', numeric: true }),
      f('startsAt', 'Starts (' + zone + ')', 'datetime-local'), f('endsAt', 'Ends (' + zone + ')', 'datetime-local'),
      ...['standard', 'premium', 'vip'].map(name => f(name, label(name) + ' price', 'number', { min: 0, max: 99999999.99, step: '0.01' }))],
    columns: [{ label: 'Event', render: row => row.event }, { label: 'Venue', render: row => row.venue },
      { label: 'Starts', render: row => when(row.startsAt) }, { label: 'Status', render: status('status') }]
  },
  users: {
    singular: 'user', fields: [f('role', 'Role', 'select', { options: options(['CUSTOMER', 'ORGANIZER', 'ADMIN']) })],
    columns: [{ label: 'Name', render: row => row.name }, { label: 'Email', render: row => row.email }, { label: 'Role', render: status('role') }]
  }
};

function Field({ field, record, lookups }) {
  const { name, label, type, optional, source, numeric, options, ...props } = field;
  const value = record?.[name] ?? '';
  let control;
  if (type === 'select') control = <select name={name} defaultValue={value} required={!optional} disabled={name === 'eventId' && !!record?.id}>
    <option value="">Choose {label.toLowerCase()}</option>{(options ?? lookups[source] ?? []).map(([key, title]) => <option key={key} value={key}>{title}</option>)}</select>;
  else if (type === 'textarea') control = <textarea name={name} defaultValue={value} required={!optional} rows={4} {...props} />;
  else control = <input name={name} type={type} defaultValue={type === 'datetime-local' ? String(value).slice(0, 16) : value} required={!optional} {...props} />;
  return <label className={type === 'textarea' ? 'wideField' : ''}>{label}{control}</label>;
}

function Management({ kind, startNew }) {
  const { user } = useUser();
  const announce = useToast();
  const meta = config[kind];
  const [venue, setVenue] = useState('');
  const [operation, setOperation] = useState(startNew ? { type: 'create' } : null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const state = useLoad(async () => {
    const lookupVenues = ['seats', 'sessions'].includes(kind) ? await all('/venues', { manage: kind === 'seats' }) : [];
    const events = kind === 'sessions' ? await all('/events', { manage: true }) : [];
    const venueId = venue || lookupVenues[0]?.id;
    const rows = kind === 'seats' ? (venueId ? await get('/seats', { venueId }) : []) : await all('/' + kind, { manage: true });
    return { rows, venueId, venues: lookupVenues.map(item => [item.id, item.name]), events: events.map(item => [item.id, item.title]) };
  }, [kind, venue]);
  function act(type, record, next) { setError(''); setOperation({ type, record, next }); }
  async function submit(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    const { record, type, next } = operation;
    const path = '/' + kind + (record ? '/' + record.id : '');
    setBusy(true); setError('');
    try {
      if (type === 'delete') await api.delete(path);
      else if (kind === 'users') await api.patch(path + '/role', { role: values.get('role') });
      else if (type === 'status' && kind === 'events') await api.patch(path + '/status', { status: next });
      else if (type === 'status') {
        const { eventId, venueId, startsAt, endsAt, standard, premium, vip } = record;
        await api.put(path, { eventId, venueId, startsAt, endsAt, standard, premium, vip, status: next });
      } else {
        const data = Object.fromEntries(meta.fields.map(field => {
          let value = values.get(field.name) ?? record?.[field.name] ?? '';
          if (field.type === 'number' || field.numeric) value = value === '' ? null : Number(value);
          return [field.name, value];
        }));
        if (kind === 'seats') data.venueId = Number(state.data.venueId);
        if (kind === 'sessions') data.status = record?.status ?? 'SCHEDULED';
        await api[record ? 'put' : 'post'](path, data);
      }
      announce(type === 'delete' ? 'Record deleted.' : 'Changes saved.');
      setOperation(null); state.reload();
    } catch (error) { setError(problem(error)); }
    finally { setBusy(false); }
  }
  const columns = [...meta.columns, { label: 'Actions', render: row => <div className="rowActions">
    <button className="button outline compact" disabled={(kind === 'users' && row.id === user.id) || (['events', 'sessions'].includes(kind) && ['CANCELLED', 'COMPLETED'].includes(row.status))} onClick={() => act('edit', row)}>{kind === 'users' ? 'Change role' : 'Edit'}</button>
    {kind === 'events' && row.status === 'DRAFT' && <button className="button outline compact" onClick={() => act('status', row, 'PUBLISHED')}>Publish</button>}
    {((kind === 'events' && ['DRAFT', 'PUBLISHED'].includes(row.status)) || (kind === 'sessions' && row.status === 'SCHEDULED' && row.startsAt > nowLocal())) && <button className="button outline compact" onClick={() => act('status', row, 'CANCELLED')}>Cancel</button>}
    {((kind === 'events' && row.status === 'PUBLISHED') || (kind === 'sessions' && row.status === 'SCHEDULED' && row.endsAt <= nowLocal())) && <button className="button outline compact" onClick={() => act('status', row, 'COMPLETED')}>Complete</button>}
    {(kind !== 'events' || row.status === 'DRAFT') && <button className="button outline compact" disabled={kind === 'users' && row.id === user.id} onClick={() => act('delete', row)}>Delete</button>}
  </div> }];
  return <Result state={state}>{data => <>
    <div className="manageToolbar">
      {kind === 'seats' && <label>Venue<select value={data.venueId || ''} onChange={event => setVenue(event.target.value)}>{data.venues.map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></label>}
      {kind !== 'users' && <button className="button burgundy" disabled={kind === 'seats' && !data.venueId} onClick={() => act('create')}><Plus size={18} /> Add {meta.singular}</button>}
    </div>
    <DataTable columns={columns} rows={data.rows} />
    {operation && <Modal title={operation.type === 'status' ? 'Change ' + meta.singular + ' status' : label(operation.type) + ' ' + meta.singular} onClose={() => { if (!busy) setOperation(null); }}>
      <form onSubmit={submit}>
        {operation.type === 'delete' ? <p>Delete this {meta.singular}?</p>
          : operation.type === 'status' ? <p>Set this {meta.singular} to {label(operation.next).toLowerCase()}?{operation.next === 'CANCELLED' && ' Affected reservations will be cancelled and customers notified.'}</p>
          : <div className="formGrid">{meta.fields.map(field => <Field key={field.name} field={field} record={operation.record} lookups={data} />)}</div>}
        {error && <p className="formError" role="alert">{error}</p>}
        <button className="button burgundy" disabled={busy}>{busy ? 'Saving…' : operation.type === 'delete' ? 'Delete' : 'Save'}</button>
      </form>
    </Modal>}
  </>}</Result>;
}

function Recommendations() {
  const [criteria, setCriteria] = useState(null);
  const state = useLoad(signal => criteria ? get('/venues/recommendations', criteria, signal) : [], [criteria]);
  const fields = [
    f('audience', 'Expected audience', 'number', { min: 1, max: 100000 }),
    f('category', 'Event category', 'select', { options: options(categories) }),
    f('date', 'Preferred date', 'date', { min: nowLocal().slice(0, 10) }),
    f('budget', 'Hire budget', 'number', { min: 0, step: '0.01' }),
    f('equipment', 'Required equipment (comma separated)', 'text', { optional: true, maxLength: 500 })
  ];
  return <>
    <p>Match venues by capacity, date, budget and equipment. Venue type and fit determine the ranking.</p>
    <form className="formPanel" onSubmit={event => { event.preventDefault(); setCriteria(Object.fromEntries(new FormData(event.currentTarget))); }}>
      <div className="formGrid">{fields.map(field => <Field key={field.name} field={field} />)}</div>
      <button className="button burgundy" disabled={criteria && state.loading}>Find matching venues <ArrowRight size={17} /></button>
    </form>
    {criteria && <Result state={state} empty={!state.data?.length} emptyText="No venues meet these requirements.">{items => <div className="recordGrid recommended">
      {items.map(item => <article className="record" key={item.venue.id}><VenueCard venue={item.venue} /><h3>Match score {item.score}/100</h3>
        <ul>{item.reasons.map(reason => <li key={reason}>{reason}</li>)}</ul></article>)}
    </div>}</Result>}
  </>;
}
