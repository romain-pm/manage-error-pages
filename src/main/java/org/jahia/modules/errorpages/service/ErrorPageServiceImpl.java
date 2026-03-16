package org.jahia.modules.errorpages.service;

import javax.jcr.NodeIterator;
import javax.jcr.RepositoryException;
import javax.jcr.query.Query;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.jahia.exceptions.JahiaBadRequestException;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.decorator.JCRUserNode;
import org.jahia.services.render.RenderContext;
import org.jahia.services.usermanager.JahiaUser;
import org.jahia.services.usermanager.JahiaUserManagerService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * OSGI DS component that provides error-page lookup for the error handler.
 */
@Component(service = ErrorPageService.class, immediate = true)
public class ErrorPageServiceImpl implements ErrorPageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ErrorPageServiceImpl.class);

    @Reference
    private JahiaUserManagerService jahiaUserManagerService;

    /**
     * Finds the {@code error-pages} node anywhere under the given
     * site path, using a JCR SQL2 query with a limit of 1.
     */
    @Override
    public JCRNodeWrapper getErrorPagesNode(JCRSessionWrapper session, String sitePath)
            throws RepositoryException {
        String sql = "SELECT * FROM [" + ERROR_PAGES_NODE_TYPE + "]"
                + " WHERE ISDESCENDANTNODE('" + sitePath + "')";
        Query query = session.getWorkspace().getQueryManager()
                .createQuery(sql, Query.JCR_SQL2);
        query.setLimit(1);
        NodeIterator nodes = query.execute().getNodes();
        return nodes.hasNext() ? (JCRNodeWrapper) nodes.next() : null;
    }

    @Override
    public JCRNodeWrapper getNode(JCRSessionWrapper session, String path) {
        try {
            return session.getNode(path);
        } catch (RepositoryException e) {
            LOGGER.debug(e.getMessage(), e);
            return null;
        }
    }

    @Override
    public RenderContext createRenderContext(HttpServletRequest req,
            HttpServletResponse resp, JahiaUser user) {
        RenderContext context = new RenderContext(req, resp, user);
        int index = req.getPathInfo().indexOf("/", 1);
        if (index == -1 || index == req.getPathInfo().length() - 1) {
            throw new JahiaBadRequestException("Invalid path");
        }
        context.setServletPath(req.getServletPath() + req.getPathInfo().substring(0, index));
        return context;
    }

    @Override
    public JCRUserNode lookupRootUser() {
        return jahiaUserManagerService.lookupRootUser();
    }
}
