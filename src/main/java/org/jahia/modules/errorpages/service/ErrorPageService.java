package org.jahia.modules.errorpages.service;

import javax.jcr.RepositoryException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.decorator.JCRUserNode;
import org.jahia.services.render.RenderContext;
import org.jahia.services.usermanager.JahiaUser;

/**
 * Service to manage the custom error page configuration node and resolve
 * which page should be rendered for a given HTTP error code.
 *
 * The error pages node {@code error-pages} of type
 * {@code jnt:errorPages} lives directly under each site root
 * ({@code /sites/<siteKey>/error-pages}). Each error code is a
 * weakreference property named {@code page400}, {@code page401}, etc.
 */
public interface ErrorPageService {

    /** Node name under the site root. */
    String ERROR_PAGES_NODE_NAME = "error-pages";

    /** Primary node type of the error pages node. */
    String ERROR_PAGES_NODE_TYPE = "jnt:errorPages";

    /** Property name pattern: {@code page<errorCode>} (e.g. {@code page404}). */
    static String propertyNameForCode(int code) {
        return "page" + code;
    }

    /**
     * Returns the error pages node if it exists, or {@code null} otherwise.
     * Never creates the node — creation is handled by the UI via Content Editor.
     */
    JCRNodeWrapper getErrorPagesNode(JCRSessionWrapper session, String sitePath)
            throws RepositoryException;

    JCRNodeWrapper getNode(JCRSessionWrapper session, String path);

    RenderContext createRenderContext(HttpServletRequest req,
            HttpServletResponse resp, JahiaUser user);

    JCRUserNode lookupRootUser();
}
