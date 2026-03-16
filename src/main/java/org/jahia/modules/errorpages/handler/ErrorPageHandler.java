package org.jahia.modules.errorpages.handler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.jcr.AccessDeniedException;
import javax.jcr.ItemNotFoundException;
import javax.jcr.PathNotFoundException;
import javax.jcr.RepositoryException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang.StringUtils;
import org.jahia.api.Constants;
import org.jahia.bin.errors.ErrorHandler;
import org.jahia.exceptions.JahiaBadRequestException;
import org.jahia.exceptions.JahiaNotFoundException;
import org.jahia.exceptions.JahiaRuntimeException;
import org.jahia.exceptions.JahiaUnauthorizedException;
import org.jahia.modules.errorpages.ErrorPageRequestWrapper;
import org.jahia.modules.errorpages.service.ErrorPageService;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionFactory;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRTemplate;
import org.jahia.services.content.decorator.JCRSiteNode;
import org.jahia.services.render.RenderContext;
import org.jahia.services.render.RenderException;
import org.jahia.services.render.RenderService;
import org.jahia.services.render.Resource;
import org.jahia.services.render.URLResolver;
import org.jahia.services.render.URLResolverFactory;
import org.jahia.services.sites.JahiaSite;
import org.jahia.services.sites.JahiaSitesService;
import org.jahia.services.usermanager.JahiaUserManagerService;
import org.jahia.utils.LanguageCodeConverters;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * OSGI DS component that intercepts rendering exceptions and redirects to
 * custom error pages configured on the {@code error-pages} node.
 *
 * <p>
 * Error pages are stored as weakreference properties directly on
 * {@code jnt:errorPages} (e.g. {@code page404}, {@code page500}) —
 * no child nodes are used.
 * </p>
 */
@Component(service = ErrorHandler.class, immediate = true)
public class ErrorPageHandler implements ErrorHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ErrorPageHandler.class);

    @Reference
    private ErrorPageService errorPageService;

    @Reference(cardinality = ReferenceCardinality.OPTIONAL)
    private volatile URLResolverFactory urlResolverFactory;

    @Reference
    private JahiaSitesService siteService;

    @Override
    public boolean handle(Throwable e, HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        int code = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        final ErrorPageRequestWrapper requestWrapper = new ErrorPageRequestWrapper(request);

        if (e instanceof PathNotFoundException) {
            code = HttpServletResponse.SC_NOT_FOUND;
        } else if (e instanceof AccessDeniedException) {
            code = JahiaUserManagerService.isGuest(JCRSessionFactory.getInstance().getCurrentUser())
                    ? HttpServletResponse.SC_UNAUTHORIZED
                    : HttpServletResponse.SC_FORBIDDEN;
        } else if (e instanceof JahiaRuntimeException) {
            if (e instanceof JahiaBadRequestException) {
                code = HttpServletResponse.SC_BAD_REQUEST;
            } else if (e instanceof JahiaUnauthorizedException) {
                code = HttpServletResponse.SC_UNAUTHORIZED;
            } else if (e instanceof JahiaNotFoundException) {
                code = HttpServletResponse.SC_NOT_FOUND;
            }
        } else if (e instanceof ClassNotFoundException) {
            code = HttpServletResponse.SC_BAD_REQUEST;
        }

        URLResolver urlResolver = (URLResolver) requestWrapper.getAttribute("urlResolver");
        if (urlResolver == null && urlResolverFactory != null) {
            urlResolver = urlResolverFactory.createURLResolver(
                    requestWrapper.getPathInfo(), requestWrapper.getServerName(), requestWrapper);
        }
        if (urlResolver == null) {
            return false;
        }

        if (Constants.LIVE_WORKSPACE.equals(urlResolver.getWorkspace())) {
            String sitePath = null;
            if (urlResolver.getSiteInfo() != null) {
                sitePath = urlResolver.getSiteInfo().getSitePath();
            } else {
                JahiaSite defaultSite = siteService.getDefaultSite();
                if (defaultSite != null) {
                    sitePath = defaultSite.getJCRLocalPath();
                }
            }
            if (StringUtils.isNotBlank(sitePath)) {
                boolean system = (code == HttpServletResponse.SC_UNAUTHORIZED
                        || code == HttpServletResponse.SC_FORBIDDEN);
                return render(requestWrapper, response, urlResolver, sitePath, code, system);
            } else {
                LOGGER.error("Site not found for URI {}", requestWrapper.getRequestURI());
            }
        }
        return false;
    }

    public boolean render(final HttpServletRequest request, final HttpServletResponse response,
            final URLResolver urlResolver, final String sitePath,
            final int errorStatus, boolean system) {
        try {
            Locale locale = JCRTemplate.getInstance().doExecuteWithSystemSessionAsUser(
                    errorPageService.lookupRootUser().getJahiaUser(),
                    urlResolver.getWorkspace(), null,
                    (JCRSessionWrapper session) -> {
                        Locale resolverLocale = urlResolver.getLocale();
                        Iterator<?> requestLocale = request.getLocales().asIterator();
                        JahiaSite siteByKey = siteService.getSiteByKey(
                                StringUtils.substringAfterLast(sitePath, "/"), session);
                        List<Locale> siteLocales = siteByKey.getLanguagesAsLocales();
                        while (requestLocale.hasNext()) {
                            Locale next = (Locale) requestLocale.next();
                            if (siteLocales.contains(next)) {
                                resolverLocale = next;
                                break;
                            }
                        }
                        return resolverLocale;
                    });

            if (system) {
                return JCRTemplate.getInstance().doExecuteWithSystemSessionAsUser(
                        errorPageService.lookupRootUser().getJahiaUser(),
                        urlResolver.getWorkspace(), locale,
                        (JCRSessionWrapper session) -> render(session, request, response, urlResolver, sitePath,
                                errorStatus));
            } else {
                JCRSessionWrapper session = JCRSessionFactory.getInstance()
                        .getCurrentUserSession(urlResolver.getWorkspace(), locale, null);
                return render(session, request, response, urlResolver, sitePath, errorStatus);
            }
        } catch (RepositoryException e) {
            LOGGER.error("Error while rendering error page for code {}", errorStatus, e);
        }
        return false;
    }

    public boolean render(JCRSessionWrapper session, HttpServletRequest request,
            HttpServletResponse response, URLResolver urlResolver,
            String sitePath, int errorStatus) {
        try {
            JCRSiteNode site = (JCRSiteNode) session.getNode(sitePath);
            session.setFallbackLocale(
                    LanguageCodeConverters.languageCodeToLocale(site.getDefaultLanguage()));

            JCRNodeWrapper errorPagesNode = errorPageService.getErrorPagesNode(session, sitePath);
            if (errorPagesNode == null) {
                return false;
            }

            // Resolve the target page from a weakreference property (e.g. page404)
            String propertyName = ErrorPageService.propertyNameForCode(errorStatus);
            if (!errorPagesNode.hasProperty(propertyName)) {
                return false;
            }

            // JCR weakreference → resolve to the target page node
            JCRNodeWrapper pageNode = (JCRNodeWrapper) errorPagesNode
                    .getProperty(propertyName).getNode();

            RenderContext renderContext = errorPageService.createRenderContext(request, response, session.getUser());
            renderContext.setWorkspace(urlResolver.getWorkspace());
            renderContext.setSiteInfo(urlResolver.getSiteInfo());
            renderContext.setSite(site);

            Resource resource = new Resource(pageNode, "html", null,
                    Resource.CONFIGURATION_PAGE);
            renderContext.setMainResource(resource);

            String out = RenderService.getInstance().render(resource, renderContext).trim();
            response.setHeader("Content-Type", "text/html");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setStatus(errorStatus);
            response.getOutputStream().write(out.getBytes(StandardCharsets.UTF_8));
            return true;

        } catch (ItemNotFoundException e) {
            LOGGER.error("Referenced page for error {} not found or not accessible: {}",
                    errorStatus, e.getMessage());
        } catch (RepositoryException | RenderException | IOException e) {
            LOGGER.error("Error while rendering error page for code {}", errorStatus, e);
        }
        return false;
    }
}
