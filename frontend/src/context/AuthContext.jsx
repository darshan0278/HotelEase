import React, { createContext, useContext, useState, useEffect } from 'react';
import axios from 'axios';

// Create context with default values for SSR/initial render
const AuthContext = createContext({
  user: null,
  isAuthenticated: false,
  login: () => {},
  logout: () => {},
  loading: true
});

// Custom hook to use the context
export const useAuth = () => useContext(AuthContext);

// Context provider
export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [loading, setLoading] = useState(true);

  // Check authentication status on mount using the backend's auth endpoint
  useEffect(() => {
    const checkAuth = async () => {
      try {
        // Use the existing backend authentication check
        // The backend uses HttpOnly cookies, so we send credentials
        const response = await axios.get('/api/auth/me', {
          withCredentials: true,
          timeout: 5000
        });

        if (response.status === 200) {
          setUser(response.data.user);
          setIsAuthenticated(true);
        } else {
          setIsAuthenticated(false);
        }
      } catch (error) {
        // Token may have expired or user is not authenticated
        setIsAuthenticated(false);
      } finally {
        setLoading(false);
      }
    };

    checkAuth();
  }, []);

  // Login function - sets HttpOnly cookie via the backend
  const login = async (email, password) => {
    try {
      const response = await axios.post('/api/auth/login', { email, password }, {
        withCredentials: true
      });

      // After login, re-check auth status
      const meResponse = await axios.get('/api/auth/me', {
        withCredentials: true
      });

      setUser(meResponse.data.user);
      setIsAuthenticated(true);
    } catch (error) {
      throw error;
    }
  };

  // Logout function - clears the HttpOnly cookie
  const logout = async () => {
    try {
      await axios.post('/api/auth/logout', {}, {
        withCredentials: true
      });
      setUser(null);
      setIsAuthenticated(false);
    } catch (error) {
      // Even if the request fails, clear local state
      setUser(null);
      setIsAuthenticated(false);
    }
  };

  return (
    <AuthContext.Provider value={{ user, isAuthenticated, login, logout, loading }}>
      {children}
    </AuthContext.Provider>
  );
};