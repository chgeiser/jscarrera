import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import App from '../App';

describe('navegación', () => {
  it('muestra el portal QR con el identificador público', () => {
    render(
      <MemoryRouter initialEntries={['/qr/abc123']}>
        <App />
      </MemoryRouter>
    );
    expect(screen.getByTestId('qr-id')).toHaveTextContent('abc123');
  });
});
