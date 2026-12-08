import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import App from './App'
import { AuthProvider } from './auth'
import { DescriberProvider } from './describer'
import { DisplayProvider } from './display'
import './styles.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <DisplayProvider>
        <AuthProvider>
          <DescriberProvider>
            <App />
          </DescriberProvider>
        </AuthProvider>
      </DisplayProvider>
    </BrowserRouter>
  </StrictMode>,
)
