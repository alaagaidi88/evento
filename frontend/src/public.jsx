import { useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { ArrowDown, ArrowLeft, ArrowRight, CalendarDays, Clock3, MapPin, Search, Ticket, UsersRound } from 'lucide-react';
import { get, label, money, when, zone } from './api';
import { categories, categoryIcons, EventCard, Heading, Pager, Photo, Result, SearchInput, VenueCard, venueTypes } from './components';
import { useLoad } from './state';

async function eventCards(params, signal) {
  const events = await get('/events', params, signal);
  return Promise.all(events.map(async event => ({
    event, session: (await get('/sessions', { eventId: event.id, size: 1 }, signal))[0]
  })));
}

export function Home() {
  const [query, setQuery] = useState('');
  const navigate = useNavigate();
  const schedule = useLoad(signal => eventCards({ size: 3, upcoming: true }, signal), []);
  const featured = useLoad(signal => get('/events/popular', null, signal), []);
  const venues = useLoad(signal => get('/venues', { size: 3 }, signal), []);
  return <main>
    <section className="hero">
      <div className="wrap heroInner">
        <div className="heroCopy">
          <div className="eyebrow"><span /> THE ART OF EXPERIENCING EVENTS</div>
          <h1>Take your <em>seat.</em></h1>
          <p>Discover remarkable performances and the extraordinary places that bring them to life.</p>
          <div className="heroActions"><Link className="button gold" to="/events">Explore events <ArrowRight size={18} /></Link><Link className="button outline" to="/venues">Discover venues</Link></div>
        </div>
        <a href="#programme" className="heroScroll" aria-label="Scroll to the programme"><ArrowDown size={17} /></a>
      </div>
    </section>
    <div className="searchBand"><div className="wrap searchBandInner">
      <div><div className="eyebrow">THE EVENTO PROGRAMME</div><h2>Find your next evening</h2></div>
      <form onSubmit={event => { event.preventDefault(); navigate('/events?q=' + encodeURIComponent(query.trim())); }}>
        <SearchInput value={query} onChange={event => setQuery(event.target.value)} placeholder="Search performances…" />
        <button className="button burgundy"><Search size={17} /> Search</button>
      </form>
    </div></div>
    <section className="wrap section" id="programme">
      <Heading eyebrow="WHAT’S ON" title="Upcoming performances" action={<Link className="textLink" to="/events">All events <ArrowRight size={18} /></Link>} />
      <Result state={schedule} empty={!schedule.data?.length} emptyText="The next programme is coming soon.">{cards => <div className="gridCards">{cards.map(({ event, session }) => <EventCard key={event.id} event={event} session={session} />)}</div>}</Result>
    </section>
    <section className="categoryBand"><div className="wrap section">
      <Heading eyebrow="EXPLORE BY GENRE" title="Something for every audience" />
      <div className="categoryGrid">{categories.map(category => { const Icon = categoryIcons[category]; return <Link key={category} to={'/events?category=' + category}><Icon size={25} strokeWidth={1.45} /><span>{label(category)}</span></Link>; })}</div>
    </div></section>
    <section className="wrap section">
      <Heading eyebrow="THE SPACES" title="Remarkable venues" action={<Link className="textLink" to="/venues">All venues <ArrowRight size={18} /></Link>} />
      <Result state={venues} empty={!venues.data?.length}>{items => <div className="gridCards">{items.map(venue => <VenueCard key={venue.id} venue={venue} />)}</div>}</Result>
    </section>
    <section className="featuredBand"><div className="wrap section">
      <Heading eyebrow="AUDIENCE FAVOURITES" title="Featured events" />
      <Result state={featured} empty={!featured.data?.length}>
        {items => <div className="featuredList">{items.slice(0, 4).map(({ event }) => <Link to={'/events/' + event.id} key={event.id}><span><small>{label(event.category)}</small>{event.title}</span><ArrowRight size={21} /></Link>)}</div>}
      </Result>
    </div></section>
  </main>;
}

export function Explore() {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') || '';
  const category = params.get('category') || '';
  const date = params.get('date') || '';
  const sort = params.get('sort') || 'soonest';
  const page = Math.max(0, Number(params.get('page')) || 0);
  const size = 9;
  const state = useLoad(signal => eventCards({ q, category: category || undefined, date: date || undefined, sort, page, size }, signal), [q, category, date, sort, page]);
  function change(name, value) {
    const next = new URLSearchParams(params);
    if (name !== 'page') next.delete('page');
    if (value) next.set(name, value);
    else next.delete(name);
    setParams(next, { replace: name !== 'page' });
  }
  return <main><div className="pageIntro"><div className="wrap"><div className="eyebrow">THE PROGRAMME</div><h1>Explore events</h1><p>Find a performance worth making a night of.</p></div></div>
    <div className="wrap section">
      <div className="filterBar">
        <SearchInput value={q} onChange={event => change('q', event.target.value)} />
        <label>Category<select value={category} onChange={event => change('category', event.target.value)}><option value="">All categories</option>{categories.map(value => <option key={value} value={value}>{label(value)}</option>)}</select></label>
        <label>Date<input type="date" value={date} onChange={event => change('date', event.target.value)} /></label>
        <label>Sort<select value={sort} onChange={event => change('sort', event.target.value)}><option value="soonest">Soonest first</option><option value="newest">Recently added</option><option value="title">Title A–Z</option></select></label>
      </div>
      <Result state={state} empty={!state.data?.length} emptyText="No events match these filters.">{cards => <div className="gridCards">{cards.map(({ event, session }) => <EventCard key={event.id} event={event} session={session} />)}</div>}</Result>
      {!state.loading && !state.error && <Pager page={page} setPage={value => change('page', value)} count={state.data?.length || 0} size={size} />}
    </div>
  </main>;
}

export function Venues() {
  const [q, setQ] = useState('');
  const [type, setType] = useState('');
  const [page, setPage] = useState(0);
  const size = 9;
  const state = useLoad(signal => get('/venues', { q, type: type || undefined, page, size }, signal), [q, type, page]);
  return <main><div className="pageIntro"><div className="wrap"><div className="eyebrow">THE SPACES</div><h1>Discover venues</h1><p>From gilded opera houses to intimate screening rooms.</p></div></div>
    <div className="wrap section"><div className="filterBar">
      <SearchInput value={q} placeholder="Search venues" onChange={event => { setQ(event.target.value); setPage(0); }} />
      <label>Type<select value={type} onChange={event => { setType(event.target.value); setPage(0); }}><option value="">All types</option>{venueTypes.map(value => <option key={value} value={value}>{label(value)}</option>)}</select></label>
    </div><Result state={state} empty={!state.data?.length} emptyText="No venues match these filters.">{items => <div className="gridCards">{items.map(venue => <VenueCard key={venue.id} venue={venue} />)}</div>}</Result>
    {!state.loading && !state.error && <Pager page={page} setPage={setPage} count={state.data?.length || 0} size={size} />}</div>
  </main>;
}

function Sessions({ sessions, venue = false }) {
  if (!sessions.length) return <p className="state">There are no upcoming sessions.</p>;
  return <div className="sessionList">{sessions.map(session => <article className="sessionLine" key={session.id}>
    <div className="sessionIcon"><CalendarDays size={23} /></div><div><h3>{venue ? <Link to={'/events/' + session.eventId}>{session.event}</Link> : when(session.startsAt)}</h3>
    <div className="eventMeta"><span><MapPin size={15} /><Link to={'/venues/' + session.venueId}>{session.venue}</Link></span>{venue && <span>{when(session.startsAt)}</span>}</div></div>
    <div className="sessionAction"><span>From {money(Math.min(session.standard, session.premium, session.vip))}</span><Link className="button burgundy compact" to={'/sessions/' + session.id + '/book'}>Choose seats <ArrowRight size={16} /></Link></div>
  </article>)}</div>;
}

export function Details({ type }) {
  const { id } = useParams();
  const event = type === 'events';
  const state = useLoad(async signal => {
    const [item, sessions] = await Promise.all([get('/' + type + '/' + id, null, signal),
      get('/sessions', event ? { eventId: id, size: 100 } : { venueId: id, size: 100 }, signal)]);
    return { item, sessions };
  }, [id, type]);
  return <main><Result state={state}>{({ item, sessions }) => <>
    <div className="detailIntro"><div className="wrap detailGrid">
      <div><Link className="backLink" to={'/' + type}><ArrowLeft size={16} /> {event ? 'All events' : 'All venues'}</Link>
        <div className="eyebrow">{label(event ? item.category : item.type)}</div><h1>{event ? item.title : item.name}</h1>
        <p>{item.description}</p><div className="eventMeta">{event ? <span><Clock3 size={17} /> {item.duration} minutes</span> : <><span><MapPin size={17} /> {item.address}</span><span><UsersRound size={17} /> {item.capacity} seats</span></>}</div>
      </div><Photo src={event ? item.posterUrl : item.imageUrl} className="detailPhoto" eager />
    </div></div>
    {!event && <div className="wrap facilities"><h2>Facilities</h2><div className="pillList">{item.equipment ? item.equipment.split(',').map(v => <span key={v}>{v.trim()}</span>) : <span>Contact the venue for facilities</span>}</div></div>}
    <div className="wrap section"><Heading eyebrow={event ? 'BOOK TICKETS' : 'THE PROGRAMME'} title={event ? 'Available sessions' : 'Upcoming events'}>All times are shown in {zone}.</Heading><Sessions sessions={sessions} venue={!event} /></div>
  </>}</Result></main>;
}
