import React from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Route, Routes, useLocation } from 'react-router-dom';
import { useEffect } from 'react';
import { Auth, RequireUser } from './auth';
import { Book, Confirmation, TicketPage, VerifyTicket } from './booking';
import { Footer, Navbar } from './components';
import { Dashboard } from './dashboard';
import { Details, Explore, Home, Venues } from './public';
import { Providers } from './state';
import './styles.css';

function App() {
  const { pathname } = useLocation();
  useEffect(() => { window.scrollTo({ top: 0, behavior: 'instant' }); }, [pathname]);
  return <Providers><a className="skipLink" href="#main-content">Skip to content</a><Navbar /><div id="main-content" tabIndex={-1}><Routes>
    <Route path="/" element={<Home />} />
    <Route path="/events" element={<Explore />} /><Route path="/events/:id" element={<Details type="events" />} />
    <Route path="/venues" element={<Venues />} /><Route path="/venues/:id" element={<Details type="venues" />} />
    <Route path="/sessions/:id/book" element={<Book key={pathname} />} />
    <Route path="/login" element={<Auth key="login" />} /><Route path="/register" element={<Auth key="register" register />} />
    <Route path="/verify" element={<VerifyTicket />} />
    <Route element={<RequireUser />}><Route path="/dashboard/:section?" element={<Dashboard />} />
      <Route path="/booking/:id" element={<Confirmation />} /><Route path="/tickets/:code" element={<TicketPage />} />
    </Route>
    <Route path="*" element={<main className="wrap section"><h1>Page not found</h1><Link className="textLink" to="/">Return home</Link></main>} />
  </Routes></div><Footer /></Providers>;
}

createRoot(document.getElementById('root')).render(<BrowserRouter><App /></BrowserRouter>);
