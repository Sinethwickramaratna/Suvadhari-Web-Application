import React from 'react';
import { Routes, Route } from 'react-router-dom';
import HomePage from './Pages/Public/Home Page';
import HowItWorks from './Pages/Public/HowItWorks';
import Features from './Pages/Public/Features';
import AboutUs from './Pages/Public/AboutUs';
import ContactUs from './Pages/Public/ContactUs';
import Login from './Pages/Public/Login';
import Registration from './Pages/Public/Registration';
import ForgotPassword from './Pages/Public/ForgotPassword';
import VerifyEmail from './Pages/Public/VerifyEmail';
import RegistrationSuccess from './Pages/Public/RegistrationSuccess';
import ResetPassword from './Pages/Public/ResetPassword';
import ResetPasswordSuccess from './Pages/Public/ResetPasswordSuccess';
import PatientDashboard from './Pages/PatientPortal/Dashboard';
import FamilyMembers from './Pages/PatientPortal/FamilyMembers';
import RolePortalHome from './Pages/Portal/RolePortalHome';
import NotFound from './Pages/Public/NotFound';
import ScrollToTop from './components/ScrollToTop';
import MotionEffects from './components/MotionEffects';
import { RedirectIfAuthenticated, RequireRole } from './auth/RouteGuards';
import { ROLES } from './auth/roles';

const patientOnly = [ROLES.PATIENT];

function App() {
  return (
    <>
    <ScrollToTop />
    <MotionEffects />
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/how-it-works" element={<HowItWorks />} />
      <Route path="/features" element={<Features />} />
      <Route path="/about" element={<AboutUs />} />
      <Route path="/contact" element={<ContactUs />} />
      <Route path="/login" element={<RedirectIfAuthenticated><Login /></RedirectIfAuthenticated>} />
      <Route path="/register" element={<RedirectIfAuthenticated><Registration /></RedirectIfAuthenticated>} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/verify-email" element={<VerifyEmail />} />
      <Route path="/registration-success" element={<RegistrationSuccess />} />
      <Route path="/reset-password" element={<ResetPassword />} />
      <Route path="/reset-password-success" element={<ResetPasswordSuccess />} />

      {/* Role-based views: the role comes from the signed-in user's token. */}
      <Route path="/patient-dashboard" element={<RequireRole roles={patientOnly}><PatientDashboard /></RequireRole>} />
      <Route path="/family-members" element={<RequireRole roles={patientOnly}><FamilyMembers /></RequireRole>} />
      <Route path="/doctor-dashboard" element={<RequireRole roles={[ROLES.DOCTOR]}><RolePortalHome /></RequireRole>} />
      <Route path="/admin-dashboard" element={<RequireRole roles={[ROLES.ADMIN]}><RolePortalHome /></RequireRole>} />
      <Route path="/pharmacy-dashboard" element={<RequireRole roles={[ROLES.PHARMACY]}><RolePortalHome /></RequireRole>} />

      <Route path="*" element={<NotFound />} />
    </Routes>
    </>
  );
}

export default App;
