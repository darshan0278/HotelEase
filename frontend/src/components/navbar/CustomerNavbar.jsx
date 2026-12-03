import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { FaBars } from 'react-icons/fa';
import { Button, Collapse } from 'react-bootstrap';

const CustomerNavbar = () => {
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <nav className="navbar navbar-expand-lg navbar-light bg-white border-bottom border-primary px-3">
      <div className="container-fluid">
        <Link to="/" className="navbar-brand" style={{ color: 'var(--primary)' }}>
          <span className="fw-bold">HotelEase</span>
        </Link>

        <Button
          variant="outline-primary"
          className="navbar-toggler"
          type="button"
          onClick={() => setOpen(!open)}
          aria-controls="navbarNav"
          aria-expanded={open}
          aria-label="Toggle navigation"
        >
          <FaBars className="fs-6" style={{ color: 'var(--primary)' }} />
        </Button>

        <Collapse in={open}>
          <div id="navbarNav" className="navbar-collapse">
            <ul className="navbar-nav ms-auto align-items-lg-center gap-2">
              <li className="nav-item">
                <Link to="/" className="nav-link">Home</Link>
              </li>
              {user?.role === 'CUSTOMER' && (<>
                <li className="nav-item"><Link to="/bookings" className="nav-link">My bookings</Link></li>
                <li className="nav-item"><Link to="/profile" className="nav-link">Profile</Link></li>
              </>)}
              {isAuthenticated ? (
                <>
                  {user?.role === 'ADMIN' && (
                    <li className="nav-item">
                      <Link to="/admin" className="nav-link">Admin</Link>
                    </li>
                  )}
                  <li className="nav-item">
                    <span className="nav-link text-muted">{user?.fullName || user?.email}</span>
                  </li>
                  <li className="nav-item">
                    <Button variant="outline-danger" size="sm" onClick={handleLogout}>
                      Logout
                    </Button>
                  </li>
                </>
              ) : (
                <>
                  <li className="nav-item">
                    <Link to="/login" className="nav-link">Login</Link>
                  </li>
                  <li className="nav-item">
                    <Link to="/register" className="nav-link">Register</Link>
                  </li>
                </>
              )}
            </ul>
          </div>
        </Collapse>
      </div>
    </nav>
  );
};

export default CustomerNavbar;
