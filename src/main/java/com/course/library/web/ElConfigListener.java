package com.course.library.web;

import jakarta.el.RecordELResolver;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.jsp.JspFactory;

/**
 * Our DTOs are Java records. Jakarta EL 6 can read record components ({@code ${book.title}}
 * calls {@code book.title()}) through {@link RecordELResolver}, but WildFly's JSP engine does not
 * register that resolver by default, so we add it once when the application starts.
 */
@WebListener
public class ElConfigListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        JspFactory.getDefaultFactory()
                .getJspApplicationContext(event.getServletContext())
                .addELResolver(new RecordELResolver());
    }
}
