import { useQuery } from "@apollo/client";
import { Button, DataTable, Edit, Header, LayoutContent, Paper, Tooltip } from "@jahia/moonstone";
import React, { useMemo } from "react";
import { useTranslation } from "react-i18next";
import {
  type ErrorPagesData,
  type PageRef,
  GET_ERROR_PAGES,
  errorPagesPath,
} from "./errorPagesQuery.ts";

// ─── Constants ───────────────────────────────────────────────────────────────

/**
 * Supported HTTP error codes with their i18n keys and fallback descriptions.
 * These correspond to the weakreference properties defined in jnt:errorPages.
 */
const ERROR_PAGES = [
  { code: 400, descKey: "errorCode.400", desc: "Bad Request" },
  { code: 401, descKey: "errorCode.401", desc: "Unauthorized" },
  { code: 403, descKey: "errorCode.403", desc: "Forbidden" },
  { code: 404, descKey: "errorCode.404", desc: "Not Found" },
  { code: 500, descKey: "errorCode.500", desc: "Internal Server Error" },
] as const;

/**
 * Build timestamp for debugging (only visible in dev builds).
 * Remove or make conditional for production.
 */
const BUILD_TIME = new Date().toISOString();

// ─── Types ───────────────────────────────────────────────────────────────────

/** Row data structure for the error pages DataTable */
type ErrorPageRow = {
  id: string;
  code: number;
  description: string;
  pageUuid: PageRef;
};

/**
 * Jahia Content Editor API exposed on the parent window.
 * This API is available in Jahia admin context for content manipulation.
 */
interface ContentEditorAPI {
  edit: (config: { path: string }) => void;
  create: (config: {
    path: string;
    site: string;
    lang: string;
    uilang: string;
    name: string;
    primaryNodeType: string;
    nodeTypes: string[];
  }) => void;
}

// ─── Styles ──────────────────────────────────────────────────────────────────

/** Centered container for empty states and loading indicators */
const CENTERED_STATE_STYLE: React.CSSProperties = {
  display: "flex",
  flexDirection: "column",
  alignItems: "center",
  justifyContent: "center",
  padding: "48px 24px",
  gap: "12px",
  userSelect: "none",
};

/** Large heading style for empty states */
const STATE_HEADING_STYLE: React.CSSProperties = {
  fontSize: "22px",
  fontWeight: 800,
  color: "var(--color-dark)",
};

/** Body text style for empty state descriptions */
const STATE_BODY_STYLE: React.CSSProperties = {
  fontSize: "14px",
  color: "var(--color-dark)",
  opacity: 0.7,
  textAlign: "center",
  maxWidth: "340px",
  lineHeight: 1.6,
};

// ─── Helper Functions ────────────────────────────────────────────────────────

/**
 * Safely access the Content Editor API from the parent window.
 * @returns The CE_API object if available, undefined otherwise
 */
const getContentEditorAPI = (): ContentEditorAPI | undefined => {
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  return (window.parent as any).CE_API;
};

/**
 * Opens the Content Editor to edit an existing node.
 * @param path - JCR path of the node to edit
 */
const editNode = (path: string): void => {
  const api = getContentEditorAPI();
  if (api) {
    api.edit({ path });
  } else {
    console.error("[ErrorPagesPanel] Content Editor API not available");
  }
};

/**
 * Opens the Content Editor to create a new error pages configuration node.
 * @param siteKey - The site identifier where the node should be created
 */
const createNode = (siteKey: string): void => {
  const api = getContentEditorAPI();
  if (!api) {
    console.error("[ErrorPagesPanel] Content Editor API not available");
    return;
  }

  const config = {
    path: `/sites/${siteKey}`,
    site: siteKey,
    lang: window.contextJsParameters?.lang ?? "en",
    uilang: window.contextJsParameters?.uilang ?? "en",
    name: "error-pages",
    primaryNodeType: "jnt:errorPages",
    nodeTypes: ["jnt:errorPages"],
  };

  // Debug logging - remove or make conditional in production
  if (process.env.NODE_ENV !== "production") {
    console.log("[ErrorPagesPanel] Creating node with config:", config);
  }

  api.create(config);
};

// ─── Component ───────────────────────────────────────────────────────────────

/**
 * Admin panel for managing custom error pages (400, 401, 403, 404, 500).
 * Displays a DataTable with configured error pages and provides actions to
 * edit existing configuration or create new ones via Jahia's Content Editor.
 *
 * @returns React component rendering the error pages management interface
 */
export const ErrorPagesPanel = () => {
  const { t } = useTranslation();
  const siteKey = window.contextJsParameters?.siteKey ?? "systemsite";
  const path = errorPagesPath(siteKey);

  // Query error pages configuration from JCR
  const { data, loading, error } = useQuery<ErrorPagesData>(GET_ERROR_PAGES, {
    variables: { path },
    fetchPolicy: "network-only", // Always fetch fresh data
    errorPolicy: "all", // Return both data and errors
    skip: !siteKey,
  });

  const nodeExists = !error && data?.jcr?.nodeByPath != null;
  const nodeData = data?.jcr?.nodeByPath;

  /**
   * Handler for Edit/Setup button click.
   * Opens Content Editor in edit mode if node exists, otherwise in create mode.
   */
  const handleEdit = (): void => {
    if (nodeExists) {
      editNode(path);
    } else {
      createNode(siteKey);
    }
  };

  /**
   * Transform JCR node data into DataTable rows.
   * Memoized to avoid unnecessary recalculations on every render.
   */
  const tableData = useMemo<ErrorPageRow[]>(() => {
    if (!nodeExists || !nodeData) {
      return [];
    }

    return ERROR_PAGES.map(({ code, descKey, desc }) => {
      const prop = nodeData?.[`page${code}` as keyof typeof nodeData] as
        | { value: PageRef }
        | null
        | undefined;
      const pageUuid: PageRef = prop?.value ?? null;

      return {
        id: `error-${code}`,
        code,
        description: t(descKey, desc),
        pageUuid,
      };
    });
  }, [nodeExists, nodeData, t]);

  /**
   * Column definitions for the DataTable.
   * Memoized to maintain stable references and prevent unnecessary re-renders.
   */
  const columns = useMemo(
    () => [
      {
        key: "code" as const,
        label: t("table.code", "HTTP code"),
        width: "120px",
      },
      {
        key: "description" as const,
        label: t("table.description", "Description"),
        width: "200px",
      },
      {
        key: "pageUuid" as const,
        label: t("table.page", "Custom page"),
        width: "calc(100% - 320px)",
        render: (_value: unknown, row: ErrorPageRow) =>
          row.pageUuid ? (
            <span>{row.pageUuid}</span>
          ) : (
            <span style={{ opacity: 0.4 }}>{t("status.notConfigured", "—")}</span>
          ),
      },
    ],
    [t]
  );

  // Guard clause: Jahia context not available
  if (!window.contextJsParameters) {
    return (
      <Paper>
        <div style={{ padding: "24px 16px", color: "var(--color-dark)" }}>
          {t("status.error", "Could not load error page configuration.")}
        </div>
      </Paper>
    );
  }

  return (
    <LayoutContent
      header={
        <Header
          // @ts-expect-error - Moonstone Header.title types are restrictive but accept ReactNode in practice
          title={
            <>
              {t("title", "Manage error pages")}{" "}
              {process.env.NODE_ENV !== "production" && (
                <span style={{ fontSize: "0.6em", color: "#28a745", fontWeight: 400 }}>
                  Built: {BUILD_TIME}
                </span>
              )}
            </>
          }
          mainActions={
            <Tooltip label={nodeExists ? t("action.edit", "Edit") : t("action.setup", "Set up")}>
              <Button
                icon={<Edit />}
                label={nodeExists ? t("action.edit", "Edit") : t("action.setup", "Set up")}
                onClick={handleEdit}
              />
            </Tooltip>
          }
        />
      }
      // @ts-expect-error - Moonstone LayoutContent.content types are restrictive but accept ReactNode in practice
      content={
        <Paper>
          {/* Loading State */}
          {loading && (
            <div style={{ padding: "24px 16px", color: "var(--color-dark)", opacity: 0.6 }}>
              {t("status.loading", "Loading…")}
            </div>
          )}

          {/* Empty State: No error pages configured yet */}
          {!loading && !nodeExists && (
            <div style={CENTERED_STATE_STYLE}>
              <div style={{ fontSize: "56px", lineHeight: 1 }} role="img" aria-label="construction">
                🚧
              </div>
              <div style={STATE_HEADING_STYLE}>{t("status.empty", "No error pages configured yet.")}</div>
              <div style={STATE_BODY_STYLE}>
                {t("status.emptyHint", 'Click "Set up" to configure custom error pages for this site.')}
              </div>
            </div>
          )}

          {/* Data State: Display error pages table */}
          {!loading && nodeExists && (
            <DataTable<ErrorPageRow> data={tableData} primaryKey="id" columns={columns} />
          )}
        </Paper>
      }
    />
  );
};
