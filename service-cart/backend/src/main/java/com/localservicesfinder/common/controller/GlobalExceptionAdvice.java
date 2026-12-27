package com.localservicesfinder.common.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionAdvice {
    private static final Logger log=LoggerFactory.getLogger(GlobalExceptionAdvice.class);
    @ExceptionHandler({NoHandlerFoundException.class,NoResourceFoundException.class})
    public ModelAndView notFound(Exception ex) { return error("errors/404",HttpStatus.NOT_FOUND); }
    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView responseStatus(ResponseStatusException ex) {
        int status=ex.getStatusCode().value();
        if(status==404) return error("errors/404",HttpStatus.NOT_FOUND);
        if(status==403) return error("errors/403",HttpStatus.FORBIDDEN);
        return error("errors/500",HttpStatus.valueOf(status>=400&&status<600?status:500));
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView forbidden(AccessDeniedException ex) { return error("errors/403",HttpStatus.FORBIDDEN); }
    @ExceptionHandler(Exception.class)
    public ModelAndView internalError(Exception ex,HttpServletRequest request) {
        log.warn("Request failed: {} ({})",request.getRequestURI(),ex.getClass().getSimpleName());
        return error("errors/500",HttpStatus.INTERNAL_SERVER_ERROR);
    }
    private ModelAndView error(String view,HttpStatus status) { ModelAndView result=new ModelAndView(view,Map.of()); result.setStatus(status); return result; }
}
