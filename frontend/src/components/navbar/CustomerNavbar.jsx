import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { FaHotel, FaUser, FaSignOutAlt, FaBars } from 'react-icons/fa';
import { Button } from 'react-bootstrap';

const CustomerNavbar = () => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  return (
    <nav className="navbar navbar-expand-lg navbar-light bg-white border-bottom border-primary">
      <div className="container-fluid">
        <Link to="/" className="navbar-brand" style={{ color: '--primary' }}>
          <span className="fw-bold">HotelEase</span>
        </Link>

        <Button
          className="btn-navbar-toggler"
          type="button"
          data-bs-toggle="collapse"
          data-bs-target="#navbarNav"
          aria-controls="navbarNav"
          aria-expanded="false"
          aria-label="Toggle navigation"
        >
          <FaBars className="fs-6" style={{ color: '--primary' }} />
        </Button>

        <Collapse id="navbarNav" className="mx-auto">
          <ul className="navbar-nav mx-auto">
            {isAuthenticated ? (
              <>
                <li className="nav-item">
                  <Link to="/my-bookings" className="nav-link">
                    My Bookings
                  </Link>
                </li>
                <li className="nav-item">
                  <Link to="/my-reviews" className="nav-link">
                    My Reviews
                  </Link>
                </li>
                <li className="nav-item">
                  <Link to="/profile" className="nav-link">
                    Profile
                  </Link>
                </li>
                <li className="nav-item">
                  <Button
                    onClick={() => {
                      // Trigger logout via context
                      // We'll use a small workaround since Bootstrap Button doesn't directly call functions
                      window.location.href = '/logout';
                    }
                  >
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
                <li className="nav-item">
                  <Link to="/" className="nav-link">Home</Link>
                </li>
              </>
            )}
          </ul>
        </Collapse>
      </div>
    </nav>
  );
};

export default CustomerNavbar;