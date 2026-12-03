import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Button, Card, Form, Row, Col, Alert } from 'react-bootstrap';
import { FaLock, FaUser } from 'react-icons/fa';

const LoginPage = ({ admin = false }) => {
  const { isAuthenticated, user, login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to={user?.role === 'ADMIN' && admin ? '/admin' : '/'} replace />;
  }

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);

    if (!email.trim()) {
      setError('Email is required');
      setSubmitting(false);
      return;
    }

    if (!email.includes('@')) {
      setError('Please enter a valid email address');
      setSubmitting(false);
      return;
    }

    if (!password.trim()) {
      setError('Password is required');
      setSubmitting(false);
      return;
    }

    try {
      const result = await login(email, password);
      navigate(admin && result.user?.role === 'ADMIN' ? '/admin' : '/');
    } catch {
      setError('Invalid email or password. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center bg-light py-5">
      <Card style={{ width: '100%', maxWidth: '420px' }} className="shadow-sm">
        <Card.Body className="p-4">
          <h3 className="text-center mb-4">
            <FaLock className="me-2" style={{ color: 'var(--primary)' }} />{admin ? 'Admin login' : 'Login'}
          </h3>

          {error && <Alert variant="danger">{error}</Alert>}

          <Form onSubmit={handleLogin}>
            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={3}>
                <FaUser className="me-1" style={{ color: 'var(--muted)' }} />Email
              </Form.Label>
              <Col sm={9}>
                <Form.Control
                  type="email"
                  placeholder="Enter your email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </Col>
            </Form.Group>

            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={3}>
                <FaLock className="me-1" style={{ color: 'var(--muted)' }} />Password
              </Form.Label>
              <Col sm={9} className="d-flex gap-2">
                <Form.Control
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <Button
                  type="button"
                  variant="outline-secondary"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </Button>
              </Col>
            </Form.Group>

            <Button type="submit" className="w-100 mt-2" disabled={submitting}>
              {submitting ? 'Logging in...' : 'Login'}
            </Button>

            <div className="mt-3 text-center">
              <Link to="/register" style={{ color: 'var(--secondary)' }}>
                Don&apos;t have an account? Register
              </Link>
            </div>
          </Form>
        </Card.Body>
      </Card>
    </div>
  );
};

export default LoginPage;
