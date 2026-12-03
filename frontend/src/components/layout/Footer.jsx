import React from 'react';
import { Link } from 'react-router-dom';

const Footer = () => {
  return (
    <footer className="bg-dark text-white text-center py-3 mt-auto">
      <div className="container">
        <p className="mb-0">
          <Link to="/" style={{ color: 'var(--light)' }}>HotelEase</Link> &copy; {new Date().getFullYear()}
        </p>
      </div>
    </footer>
  );
};

export default Footer;