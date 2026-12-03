import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../services/api';

const AuthContext = createContext({
  user: null,
  isAuthenticated: false,
  login: async () => {},
  register: async () => {},
  logout: async () => {},
  loading: true,
});

export const useAuth = () => useContext(AuthContext);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const checkAuth = async () => {
      try {
        const response = await api.get('/auth/me', {
          withCredentials: true,
          timeout: 5000,
        });

        if (response.status === 200 && response.data) {
          setUser(response.data);
          setIsAuthenticated(true);
        } else {
          setIsAuthenticated(false);
        }
      } catch {
        setIsAuthenticated(false);
      } finally {
        setLoading(false);
      }
    };

    checkAuth();
  }, []);

  const login = async (email, password) => {
    const response = await api.post(
      '/auth/login',
      { email, password },
      { withCredentials: true }
    );
    if (response.data?.user) {
      setUser(response.data.user);
      setIsAuthenticated(true);
      return response.data;
    }
    const meResponse = await api.get('/auth/me', { withCredentials: true });
    setUser(meResponse.data);
    setIsAuthenticated(true);
    return meResponse.data;
  };

  const register = async (fullName, email, phone, password) => {
    const response = await api.post(
      '/auth/register',
      { fullName, email, phone, password },
      { withCredentials: true }
    );
    if (response.data?.user) {
      setUser(response.data.user);
      setIsAuthenticated(true);
    }
    return response.data;
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout', {}, { withCredentials: true });
    } finally {
      setUser(null);
      setIsAuthenticated(false);
    }
  };

  return (
    <AuthContext.Provider value={{ user, isAuthenticated, login, register, logout, loading }}>
      {children}
    </AuthContext.Provider>
  );
};
