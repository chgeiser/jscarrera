import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import Trabajos from '../components/Trabajos';

afterEach(cleanup);

describe('Diálogo de trabajos', () => {
  it('contiene el foco y lo devuelve al cerrar con Escape', () => {
    render(<Trabajos />);
    const opener = screen.getByRole('button', { name: /Jaula antivuelco multipunto/ });
    opener.focus();
    fireEvent.click(opener);
    const dialog = screen.getByRole('dialog');
    const first = within(dialog).getByRole('link');
    const last = within(dialog).getByRole('button', { name: 'Cerrar' });
    expect(first).toHaveFocus();
    fireEvent.keyDown(document, { key: 'Tab', shiftKey: true });
    expect(last).toHaveFocus();
    fireEvent.keyDown(document, { key: 'Tab' });
    expect(first).toHaveFocus();
    fireEvent.keyDown(document, { key: 'Escape' });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(opener).toHaveFocus();
  });
});
