import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  FaHome, FaHotel, FaBed, FaCalendarAlt,
  FaUsers, FaStar, FaChartBar, FaSignOutAlt
} from 'react-icons/fa';

const AdminSidebar = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const navItems = [
    { path: '/admin', label: 'Dashboard', icon: <FaHome /> },
    { path: '/admin/hotels', label: 'Hotels', icon: <FaHotel /> },
    { path: '/admin/rooms', label: 'Rooms', icon: <FaBed /> },
    { path: '/admin/bookings', label: 'Bookings', icon: <FaCalendarAlt /> },
    { path: '/admin/customers', label: 'Customers', icon: <FaUsers /> },
    { path: '/admin/reviews', label: 'Reviews', icon: <FaStar /> },
    { path: '/admin/reports', label: 'Reports', icon: <FaChartBar /> },
  ];

  return (
    <aside className="w-64 min-h-screen bg-dark text-white flex flex-col">
      <div className="p-4 border-b border-gray-700">
        <h2 className="text-xl font-bold text-primary">
          <span className="mr-2">🏨</span>HotelEase Admin
        </h2>
      </div>

      <nav className="flex-1 py-4">
        <ul className="space-y-1 px-3">
          {navItems.map((item) => (
            <li key={item.path}>
              <NavLink
                to={item.path}
                className={({ isActive }) =>
                  `flex items-center px-3 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-primary/20 text-primary border-l-4 border-primary'
                      : 'text-gray-300 hover:bg-gray-700 hover:text-white'
                  }`
                }
              >
                <span className="mr-3 text-lg">{item.icon}</span>
                {item.label}
              </NavLink>
            </li>
          ))}

          <li>
            <hr className="border-gray-700 my-4" />
          </li>

          <li>
            <button
              type="button"
              className="w-full flex items-center px-3 py-2.5 rounded-lg text-sm font-medium text-gray-300 hover:bg-gray-700 hover:text-white transition-colors"
              onClick={async () => {
                await logout();
                navigate('/login');
              }}
            >
              <FaSignOutAlt className="mr-3 text-lg" />
              Logout
            </button>
          </li>
        </ul>
      </nav>

      <div className="p-4 border-t border-gray-700">
        <div className="flex items-center space-x-3">
          <div className="w-8 h-8 rounded-full bg-primary flex items-center justify-center text-white text-sm">
            {user?.fullName?.charAt(0) || 'A'}
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-white truncate">{user?.fullName || 'Admin'}</p>
            <p className="text-xs text-gray-400">Administrator</p>
          </div>
        </div>
      </div>
    </aside>
  );
};

export default AdminSidebar;