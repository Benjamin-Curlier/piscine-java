import {themes as prismThemes} from 'prism-react-renderer';
import type {Config} from '@docusaurus/types';
import type * as Preset from '@docusaurus/preset-classic';

// This runs in Node.js - Don't use client-side code here (browser APIs, JSX...)

const config: Config = {
  title: 'Piscine Java',
  tagline: 'De votre première ligne de Java à une API Spring Boot',
  favicon: 'img/logo.svg',

  future: {
    v4: true,
  },

  // Les liens internes sont relatifs à la racine du serveur local.
  url: process.env.COURSES_URL || 'http://127.0.0.1:8800',
  trailingSlash: true,
  baseUrl: '/',

  // Configuration GitHub Pages — utile pour la phase de dev/preview
  organizationName: 'Benjamin-Curlier',
  projectName: 'piscine-java',

  onBrokenLinks: 'throw',

  markdown: {
    hooks: {
      onBrokenMarkdownLinks: 'throw',
    },
  },

  i18n: {
    defaultLocale: 'fr',
    locales: ['fr'],
  },

  presets: [
    [
      'classic',
      {
        docs: {
          sidebarPath: './sidebars.ts',
        },
        sitemap: false,
        blog: false,
        theme: {
          customCss: './src/css/custom.css',
        },
      } satisfies Preset.Options,
    ],
  ],

  themeConfig: {
    colorMode: {
      respectPrefersColorScheme: true,
    },
    navbar: {
      title: 'Piscine Java',
      logo: {
        alt: 'Logo Piscine Java',
        src: 'img/logo.svg',
      },
      items: [
        {
          type: 'docSidebar',
          sidebarId: 'coursSidebar',
          position: 'left',
          label: 'Cours',
        },
        {
          to: '/docs/parcours/',
          label: 'Les neuf étapes',
          position: 'left',
        },
        {
          to: '/docs/lancer-la-piscine/',
          label: 'Mode d’emploi',
          position: 'right',
        },
      ],
    },
    footer: {
      style: 'dark',
      links: [{
        title: 'Piscine Java',
        items: [
          {label: 'Premier essai', to: '/docs/demarrage-rapide/'},
          {label: 'Les neuf étapes', to: '/docs/parcours/'},
          {label: 'Retrouver mon travail', to: '/docs/lancer-la-piscine/'},
        ],
      }, {
        title: 'Pour le formateur · en ligne',
        items: [
          {label: 'Dépôt GitHub', href: 'https://github.com/Benjamin-Curlier/piscine-java'},
        ],
      }],
    },
    prism: {
      theme: prismThemes.github,
      darkTheme: prismThemes.dracula,
      additionalLanguages: ['java', 'bash', 'yaml', 'properties', 'sql', 'http'],
    },
  } satisfies Preset.ThemeConfig,
};

export default config;
