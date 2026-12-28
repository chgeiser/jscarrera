import Header from '../components/Header';
import Hero from '../components/Hero';
import Services from '../components/Services';
import Trabajos from '../components/Trabajos';
import Contact from '../components/Contact';
import Footer from '../components/Footer';
import WhatsAppFloat from '../components/WhatsAppFloat';

export default function Home() {
  return (
    <div className="public-site">
      <Header />
      <main>
        <Hero />
        <Services />
        <Trabajos />
        <Contact />
      </main>
      <Footer />
      <WhatsAppFloat />
    </div>
  );
}
