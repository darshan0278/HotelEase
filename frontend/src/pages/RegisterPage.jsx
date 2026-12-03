import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Button, Card, Form, Row, Col, Alert } from 'react-bootstrap';
import { FaUser, FaPhone, FaEnvelope, FaLock } from 'react-icons/fa';

const RegisterPage = () => {
  const { isAuthenticated, register } = useAuth();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [formLoading, setFormLoading] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setFormLoading(true);

    if (!fullName.trim()) {
      setError('Full name is required');
      setFormLoading(false);
      return;
    }

    if (!email.trim() || !email.includes('@')) {
      setError('Please enter a valid email address');
      setFormLoading(false);
      return;
    }

    if (!phone.trim() || !/^\+?[\d\s-]{10,}$/.test(phone)) {
      setError('Please enter a valid phone number');
      setFormLoading(false);
      return;
    }

    if (!password || password.length < 8) {
      setError('Password must be at least 8 characters');
      setFormLoading(false);
      return;
    }

    if (password !== confirmPassword) {
      setError('Passwords do not match');
      setFormLoading(false);
      return;
    }

    try {
      await register(fullName, email, phone, password);
      setSuccess('Registration successful!');
      navigate('/');
    } catch {
      setError('Registration failed. Please try again.');
    } finally {
      setFormLoading(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center bg-light py-5">
      <Card style={{ width: '100%', maxWidth: '460px' }} className="shadow-sm">
        <Card.Body className="p-4">
          <h3 className="text-center mb-4">
            <FaUser className="me-2" style={{ color: 'var(--primary)' }} />Register
          </h3>

          {error && <Alert variant="danger">{error}</Alert>}
          {success && <Alert variant="success">{success}</Alert>}

          <Form onSubmit={handleRegister}>
            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={4}>
                <FaUser className="me-1" style={{ color: 'var(--muted)' }} />Full Name
              </Form.Label>
              <Col sm={8}>
                <Form.Control
                  placeholder="Enter your full name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                />
              </Col>
            </Form.Group>

            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={4}>
                <FaEnvelope className="me-1" style={{ color: 'var(--muted)' }} />Email
              </Form.Label>
              <Col sm={8}>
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
              <Form.Label column sm={4}>
                <FaPhone className="me-1" style={{ color: 'var(--muted)' }} />Phone
              </Form.Label>
              <Col sm={8}>
                <Form.Control
                  type="tel"
                  placeholder="Enter your phone"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  required
                />
              </Col>
            </Form.Group>

            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={4}>
                <FaLock className="me-1" style={{ color: 'var(--muted)' }} />Password
              </Form.Label>
              <Col sm={8}>
                <Form.Control
                  type="password"
                  placeholder="Enter a password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </Col>
            </Form.Group>

            <Form.Group as={Row} className="mb-3">
              <Form.Label column sm={4}>
                <FaLock className="me-1" style={{ color: 'var(--muted)' }} />Confirm
              </Form.Label>
              <Col sm={8}>
                <Form.Control
                  type="password"
                  placeholder="Confirm password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                />
              </Col>
            </Form.Group>

            <Button type="submit" className="w-100 mt-2" disabled={formLoading}>
              {formLoading ? 'Registering...' : 'Register'}
            </Button>

            <div className="mt-3 text-center">
              <Link to="/login" style={{ color: 'var(--secondary)' }}>
                Already have an account? Login
              </Link>
            </div>
          </Form>
        </Card.Body>
      </Card>
    </div>
  );
};

export default RegisterPage;
