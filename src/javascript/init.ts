import { registry } from "@jahia/ui-extender";
import { registerRoutes } from "./AdminPanel/routes.tsx";

export default function () {
  registry.add("callback", "manage-error-pages", {
    targets: ["jahiaApp-init:2"],
    requireModuleInstalledOnSite: "manage-error-pages",
    callback: registerRoutes,
  });
}
