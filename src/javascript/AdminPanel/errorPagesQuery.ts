import { gql } from "@apollo/client";

// ─── Constants ───────────────────────────────────────────────────────────────

/** JCR workspace to query (EDIT workspace contains draft content) */
const WORKSPACE = "EDIT";

/** Node name for the error pages configuration under each site */
const ERROR_PAGES_NODE_NAME = "error-pages";

// ─── Helper Functions ────────────────────────────────────────────────────────

/**
 * Constructs the JCR path to the error pages configuration node for a given site.
 * @param siteKey - The site identifier (e.g., "mySite", "systemsite")
 * @returns The full JCR path (e.g., "/sites/mySite/error-pages")
 */
export const errorPagesPath = (siteKey: string): string =>
  `/sites/${siteKey}/${ERROR_PAGES_NODE_NAME}`;

// ─── GraphQL Query ───────────────────────────────────────────────────────────

/**
 * GraphQL query to fetch error page configuration for a site.
 *
 * Retrieves the five weakreference properties (page400-page500) from the
 * jnt:errorPages node. Each property contains a UUID reference to a jnt:page
 * node that should be displayed for that HTTP error code.
 *
 * If the configuration node does not exist at the specified path, `nodeByPath`
 * will return null, which should be handled as an "not configured" state.
 */
export const GET_ERROR_PAGES = gql`
  query GetErrorPages($path: String!) {
    jcr(workspace: ${WORKSPACE}) {
      nodeByPath(path: $path) {
        page400: property(name: "page400") {
          value
        }
        page401: property(name: "page401") {
          value
        }
        page403: property(name: "page403") {
          value
        }
        page404: property(name: "page404") {
          value
        }
        page500: property(name: "page500") {
          value
        }
      }
    }
  }
`;

// ─── Types ───────────────────────────────────────────────────────────────────

/**
 * UUID reference to a page node, or null if not configured.
 * The UUID is a JCR node identifier that can be used to look up the page.
 */
export type PageRef = string | null;

/**
 * Shape of a single property object returned by the GraphQL query.
 * Each error code property (e.g., page400) has this structure.
 */
type ErrorPageProperty = {
  value: PageRef;
} | null;

/**
 * Complete response type for the GET_ERROR_PAGES query.
 * Represents the error pages configuration node with all five error code properties.
 */
export type ErrorPagesData = {
  jcr: {
    nodeByPath: {
      page400: ErrorPageProperty;
      page401: ErrorPageProperty;
      page403: ErrorPageProperty;
      page404: ErrorPageProperty;
      page500: ErrorPageProperty;
    } | null;
  };
};
