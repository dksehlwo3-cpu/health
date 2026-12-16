import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './ui/App';
import { loadStore } from './domain/store';
import './ui/app.css';

loadStore();
createRoot(document.getElementById('root')!).render(<StrictMode><App /></StrictMode>);
