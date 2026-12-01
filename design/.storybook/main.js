/** @type { import('@storybook/html-vite').StorybookConfig } */
const config = {
  stories: ['../src/docs/**/*.mdx', '../src/stories/**/*.stories.js'],
  addons: ['@storybook/addon-docs', '@storybook/addon-a11y'],
  framework: { name: '@storybook/html-vite', options: {} },
  core: { disableTelemetry: true },
};
export default config;
