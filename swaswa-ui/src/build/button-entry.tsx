// Migration entry: draw the existing canonical shadcn Button with swaswa-react's shared page runtime.
import './ui/src/index.css';
import { Button } from './ui/src/components/ui/button';

const { register } = (window as Window & { __swaswaReact: { register: (name: string, component: unknown) => void } }).__swaswaReact;
register('Button', Button);

const root = document.documentElement;
const system = matchMedia('(prefers-color-scheme: dark)');
const follow = () => {
  const scheme = root.style.colorScheme;
  root.classList.toggle('dark', scheme === 'dark' || (scheme !== 'light' && system.matches));
};
follow();
system.addEventListener('change', follow);
new MutationObserver(follow).observe(root, { attributes: true, attributeFilter: ['style'] });
