import { Route, Routes } from 'react-router-dom';
import Home from './pages/Home';
import QrPortal from './pages/QrPortal';
import AppHome from './pages/AppHome';
import './tailwind.css';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/qr/:publicId" element={<QrPortal />} />
      <Route path="/app/*" element={<AppHome />} />
      <Route path="*" element={<Home />} />
    </Routes>
  );
}
