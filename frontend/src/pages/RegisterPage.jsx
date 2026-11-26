import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';
import { Input, Button, Card, CardBody, FormGroup, FormLabel, Row, Col, Alert } from 'react-bootstrap';
import { FaUser, FaPhone, FaEnvelope } from 'react-icons/fa';

const RegisterPage = () => {
  const { user, isAuthenticated, login, loading } = useAuth();

  // If already logged in, redirect to home
  if (isAuthenticated) {
    return null;
  }

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [formLoading, setFormLoading] = useState(false);

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setFormLoading(true);

    // Validation
    if (!fullName.trim()) {
      setError('Full name is required');
      setFormLoading(false);
      return;
    }

    if (!email.trim()) {
      setError('Email is required');
      setFormLoading(false);
      return;
    }

    if (!email.includes('@')) {
      setError('Please enter a valid email address');
      setFormLoading(false);
      return;
    }

    if (!phone.trim()) {
      setError('Phone number is required');
      setFormLoading(false);
      return;
    }

    if (!/^\+?[\d\s-]{10,}$/.test(phone)) {
      setError('Please enter a valid phone number');
      setFormLoading(false);
      return;
    }

    if (!password) {
      setError('Password is required');
      setFormLoading(false);
      return;
    }

    if (password.length < 8) {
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
      await login(fullName, email, phone, password);
      setSuccess('Registration successful! Please login.');
      setError('');
    } catch (err) {
      setError('Registration failed. Please try again.');
    } finally {
      setFormLoading(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-center bg-primary">
      <Card width="100%" maxWidth="420px">
        <CardBody>
          <h3 className="text-center mb-4">
            <FaUser className="me-2" style={{ color: '--primary' }} />Register
          </h3>

          {error && (
            <Alert variant="danger" dismissal>Error: {error}</Alert>
          )}

          {success && (
            <Alert variant="success" dismissal>Success: {success}</Alert>
          )}

          <form onSubmit={handleRegister}>
            <FormGroup row>
              <FormLabel sm={2} style={{ textAlign: 'right' }}>
                <FaUser className="mr-2" style={{ color: '--muted' }} />Full Name
              </FormLabel>
              <Col sm={10}>
                <Input
                  placeholder="Enter your full name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2} style={{ textAlign: 'right' }}>
                <FaEnvelope className="mr-2" style={{ color: '--muted' }} />Email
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
                <FaPhone className="mr-2" style={{ color: '--muted' }} />Phone
              </FormLabel>
              <Col sm={10}>
                <Input
                  type="tel"
                  placeholder="Enter your phone"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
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
                  type="password"
                  placeholder="Enter a password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2} style={{ textAlign: 'right' }}>
                <FaLock className="mr-2" style={{ color: '--muted' }} />Confirm Password
              </FormLabel>
              <Col sm={10}>
                <Input
                  type="password"
                  placeholder="Confirm password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                />
              </Col>
            </FormGroup>

            <Button type="submit" width="100%" className="mt-3" disabled={formLoading}>
              {formLoading ? 'Registering...' : 'Register'}
            </Button>

            <div className="mt-3 text-center">
              <Link to="/login" style={{ color: '--secondary' }}>
                Already have an account? Login
              </Link>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  );
};

export default RegisterPage;