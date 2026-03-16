import { registry } from "@jahia/ui-extender";
import i18n from "i18next";
import { I18nextProvider } from "react-i18next";
import { AdminPanel } from "./AdminPanel.tsx";

/**
 * Jahia moonstone icon helper - converts icon name to component.
 * Available globally via window.jahia.moonstone.toIconComponent
 */
declare global {
  interface Window {
    jahia: {
      moonstone: {
        toIconComponent: (iconName: string) => React.ComponentType;
      };
    };
  }
}

/**
 * Registers the admin route for managing custom error pages.
 * This adds a new entry in the Sites section of Jahia's administration.
 */
export const registerRoutes = async () => {
  // Load translations
  await i18n.loadNamespaces("manage-error-pages");

  // Keep i18next language in sync with Jahia's UI language.
  const uilang = window.contextJsParameters?.uilang ?? "en";
  if (i18n.language !== uilang) {
    await i18n.changeLanguage(uilang);
  }

  registry.add("adminRoute", "manage-error-pages", {
    targets: ["administration-sites:80"],
    icon: window.jahia.moonstone.toIconComponent("SiteWeb"),
    label: "manage-error-pages:label",
    path: "/manage-error-pages",
    defaultPath: "/manage-error-pages",
    isSelectable: true,
    render: () => (
      <I18nextProvider i18n={i18n} defaultNS="manage-error-pages">
        <AdminPanel />
      </I18nextProvider>
    ),
  });

  console.debug("%c manage-error-pages is activated", "color: #3c8cba");
};
