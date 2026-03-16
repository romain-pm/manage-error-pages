# Manage Error Pages - Jahia Module

A Jahia CMS module that provides an admin panel to configure custom error pages (400, 401, 403, 404, 500) per site.

## Project Overview

This module allows Jahia administrators to configure custom error pages through the Jahia administration interface, storing the configuration as weakreference properties on a `jnt:errorPages` node under each site.

### Key Features


## Architecture

### Backend (Java)


### Frontend (TypeScript/React)


### JCR Content Model

```cnd
[jnt:errorPages] > nt:base
 - page400 (weakreference, picker[type='page'])
 - page401 (weakreference, picker[type='page'])
 - page403 (weakreference, picker[type='page'])
 - page404 (weakreference, picker[type='page'])
 - page500 (weakreference, picker[type='page'])
```

Node path: `/sites/<siteKey>/error-pages`

## AI Session Summary

### What Was Requested

1. **Initial Request**: Upgrade Java runtime to LTS version Java 21
2. **Correction**: Target version is already Java 17 (no upgrade needed)
3. **Deployment Setup**: Create `deploy.sh` and `.env` files based on augmented-authoring project
4. **Security Scan**: Check for CVE vulnerabilities in dependencies
5. **Code Fix**: Remove non-existent `TemplateNotFoundException` reference
6. **Deployment**: Deploy module to Jahia instance

### What Was Done

#### 1. Java Upgrade Analysis (Cancelled)


#### 2. Deployment Infrastructure

Created three files for automated deployment:

**deploy.sh**


**.env** (template)


**.gitignore**


#### 3. CVE Vulnerability Scan

**Process**:


**Findings**:

  - CVE-2022-22965 (CRITICAL) - Spring4Shell RCE
  - CVE-2016-9878 (HIGH) - Directory traversal
  - CVE-2024-38819 (HIGH) - Path traversal
  1. Spring is a runtime dependency from Jahia parent (scope: `provided`)
  2. This module uses **OSGi** (`@Component`, `@Reference`), not Spring
  3. Zero Spring imports in codebase
  4. Spring runs in Jahia platform, not this module

#### 4. Code Fix

**Issue**: Compilation error - `org.jahia.exceptions.TemplateNotFoundException` doesn't exist in Jahia 8.2.3.0

**Fix**: Removed the instanceof check in `ErrorPageHandler.java` line 78-79

```java
// REMOVED:
} else if (e instanceof org.jahia.exceptions.TemplateNotFoundException) {
    code = HttpServletResponse.SC_NOT_FOUND;
```

This check was redundant as `PathNotFoundException` already handles template-not-found cases.

#### 5. Deployment

**Command**: `./deploy.sh`

**Result**: ✅ Successfully deployed


## Development Workflow

### Prerequisites


### Build

```bash
mvn clean install
```

This will:

1. Run `yarn install` (frontend dependencies)
2. Run `yarn build` (Vite bundle)
3. Compile Java sources
4. Generate OSGi bundle
5. Create JAR in `target/`

### Deploy

```bash
# 1. Configure credentials
vi .env  # Set JAHIA_URL, JAHIA_USER, JAHIA_PASS

# 2. Deploy
./deploy.sh
```

### Development Tips


## Dependencies

### Java Dependencies

```xml
<!-- Direct dependencies (all scope: provided) -->
<dependency>
    <groupId>org.osgi</groupId>
    <artifactId>org.osgi.service.component.annotations</artifactId>
    <version>1.5.0</version>
</dependency>
<dependency>
    <groupId>javax.jcr</groupId>
    <artifactId>jcr</artifactId>
    <version>2.0</version>
</dependency>
<dependency>
    <groupId>javax.servlet</groupId>
    <artifactId>javax.servlet-api</artifactId>
    <version>4.0.1</version>
</dependency>
```

**Parent POM**: `org.jahia.modules:jahia-modules:8.2.3.0`


### Frontend Dependencies


## File Structure

```
errorPages/
├── pom.xml                          # Maven build configuration
├── package.json                     # Node.js dependencies
├── vite.config.ts                   # Vite + Module Federation config
├── tsconfig.json                    # TypeScript configuration
├── mise.toml                        # Runtime version manager (Java 17, Node LTS)
├── deploy.sh                        # Deployment automation script
├── .env                             # Jahia credentials (gitignored)
├── .gitignore                       # Git exclusions
├── src/
│   ├── main/
│   │   ├── java/org/jahia/modules/errorpages/
│   │   │   ├── handler/
│   │   │   │   └── ErrorPageHandler.java          # OSGi error handler
│   │   │   ├── service/
│   │   │   │   ├── ErrorPageService.java          # Service interface
│   │   │   │   └── ErrorPageServiceImpl.java      # Service implementation
│   │   │   └── ErrorPageRequestWrapper.java       # Security wrapper
│   │   └── resources/
│   │       ├── META-INF/
│   │       │   └── definitions.cnd                # JCR node definitions
│   │       └── javascript/
│   │           ├── apps/                          # Built frontend (generated)
│   │           └── locales/
│   │               ├── en.json                    # English translations
│   │               └── fr.json                    # French translations
│   └── javascript/
│       ├── init.ts                                # Module entry point
│       ├── globals.d.ts                           # TypeScript globals
│       └── AdminPanel/
│           ├── AdminPanel.tsx                     # Main component
│           ├── ErrorPagesPanel.tsx                # Table view
│           ├── errorPagesQuery.ts                 # GraphQL queries
│           └── routes.tsx                         # Route registration
└── target/
    └── manage-error-pages-1.0.0-SNAPSHOT.jar      # Built OSGi bundle
```

## Important Notes for AI Handover

### 1. Build Requirements

  - Run `mise trust` in project root before first build
  - Manages Java 17, Node LTS, Yarn automatically

### 2. Security Considerations


### 3. Jahia Integration Points


### 4. Common Issues

**Issue**: `mise ERROR Config files not trusted`
**Fix**: Run `mise trust` in project root

**Issue**: Maven can't find parent POM
**Fix**: Check network access to `devtools.jahia.com/nexus`, or use VPN if behind corporate firewall

**Issue**: Vite build warning about `__dirname is not defined`
**Fix**: This is a known issue with @module-federation/dts-plugin in ESM mode; build still succeeds

**Issue**: Compilation error "cannot find symbol: TemplateNotFoundException"
**Fix**: Already fixed - this class doesn't exist in Jahia 8.2.3.0

### 5. Testing Checklist

Before deployment:


### 6. Future Enhancements

Potential improvements identified but not implemented:


## Version History

### 1.0.0-SNAPSHOT (Current)


## License

Dual-licensed under Apache 2.0 / JSEL (inherited from Jahia parent POM).

See parent POM comments for details: https://devtools.jahia.com/nexus/content/groups/public/org/jahia/modules/jahia-modules/8.2.3.0/jahia-modules-8.2.3.0.pom

> > > > > > > Initial commit: Manage Error Pages module
