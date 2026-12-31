import { NavLink, Route, Routes } from 'react-router-dom';
import { MenuPage } from './features/menu/MenuPage';

export function App() {
  return (
    <div style={{ maxWidth: '1100px', margin: '0 auto', padding: '1rem', width: '100%', boxSizing: 'border-box' }}>
      <header
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          borderBottom: '1px solid #ddd',
          paddingBottom: '0.75rem',
          marginBottom: '1.5rem',
        }}
      >
        <h1 style={{ margin: 0, fontSize: '1.5rem' }}>Awesome Pizza</h1>

        <nav style={{ display: 'flex', gap: '1rem' }}>
          <NavLink
            to="/"
            end
            style={({ isActive }) => ({
              fontWeight: isActive ? 'bold' : 'normal',
              textDecoration: isActive ? 'underline' : 'none',
            })}
          >
            Menu
          </NavLink>
          <NavLink
            to="/kitchen"
            style={({ isActive }) => ({
              fontWeight: isActive ? 'bold' : 'normal',
              textDecoration: isActive ? 'underline' : 'none',
            })}
          >
            Kitchen Queue
          </NavLink>
        </nav>
      </header>

      <main>
        <Routes>
          <Route path="/" element={<MenuPage />} />
          <Route
            path="/orders/:orderCode"
            element={<div>Order Tracker (coming next)</div>}
          />
          <Route
            path="/kitchen"
            element={<div>Kitchen Queue (coming next)</div>}
          />
        </Routes>
      </main>
    </div>
  );
}

export default App;