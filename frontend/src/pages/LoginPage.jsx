import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';
import { Input, Button, Card, CardBody, FormGroup, FormLabel, Row, Col, Alert } from 'react-bootstrap';
import { FaLock, FaUser } from 'react-icons/fa';

const LoginPage = () => {
  const { user, isAuthenticated, login, loading } = useAuth();

  // If already logged in, redirect to home
  if (isAuthenticated) {
    return null;
  }

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    // Client-side validation
    if (!email.trim()) {
      setError('Email is required');
      setLoading(false);
      return;
    }

    if (!email.includes('@')) {
      setError('Please enter a valid email address');
      setLoading(false);
      return;
    }

    if (!password.trim()) {
      setError('Password is required');
      setLoading(false);
      return;
    }

    try {
      await login(email, password);
      // Authentication successful - context will re-render
      setError('');
      setLoading(false);
    } catch (err) {
      setError('Invalid email or password. Please try again.');
      setLoading(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-center bg-primary">
      <Card width="100%" maxWidth="400px">
        <CardBody>
          <h3 className="text-center mb-4">
            <FaLock className="me-2" style={{ color: '--primary' }} />Login
          </h3>

          {error && (
            <Alert variant="danger" dismissal>Error: {error}</Alert>
          )}

          <form onSubmit={handleLogin}>
            <FormGroup row>
              <FormLabel sm={2} style={{ textAlign: 'right' }}>
                <FaUser className="mr-2" style={{ color: '--muted' }} />Email
              </FormLabel>
              <Col sm={10}>
                <Input
                  type="email"
                  placeholder="Enter your email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2} style={{ textAlign: 'right' }}>
                <FaLock className="mr-2" style={{ color: '--muted' }} />Password
              </FormLabel>
              <Col sm={10}>
                <Input
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <Button
                  type="button"
                  className="ms-2"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </Button>
              </Col>
            </FormGroup>

            <Button type="submit" width="100%" className="mt-3" disabled={loading}>
              {loading ? 'Logging in...' : 'Login'}
            </Button>

            <div className="mt-3 text-center">
              <Link to="/register" style={{ color: '--secondary' }}>
                Don't have an account? Register
              </Link>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  );
};

export default LoginPage;