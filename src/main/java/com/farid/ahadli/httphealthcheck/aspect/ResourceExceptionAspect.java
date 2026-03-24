package com.farid.ahadli.httphealthcheck.aspect;

import com.farid.ahadli.httphealthcheck.ExtendedHttpStatus;
import com.farid.ahadli.httphealthcheck.utility.EmailUtil;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

@Aspect
@Component
@Slf4j
public class ResourceExceptionAspect {

  ApplicationContext context;
  EmailUtil emailUtil;
  String[] emailReceivers;

  public ResourceExceptionAspect(
      ApplicationContext context,
      EmailUtil emailUtil,
      @Value("${http-health-check.email-to}") String[] emailReceivers) {
    this.context = context;
    this.emailUtil = emailUtil;
    this.emailReceivers = emailReceivers;
  }

  @Pointcut("execution(* com.farid.ahadli.httphealthcheck.utility.RestUtil.getStatusCode(..))")
  public void apiCall() {}

  @Around("apiCall()")
  public Object wrapApiCall(ProceedingJoinPoint jp) throws Throwable {
    Object obj = null;
    try {
      obj = jp.proceed();
    } catch (ResourceAccessException ex) {
      return handleResourceException(jp, ex);
    } catch (Exception ex) {
      return handleUnknownException(jp, ex, obj);
    }

    if (obj instanceof ExtendedHttpStatus) {
      ExtendedHttpStatus obj2 = (ExtendedHttpStatus) obj;
      return handleErrorAndSuccessStatusCodes(jp, obj2, obj);
    } else {
      sendEmail("unexpected return type in apicall");
      killApp();
      return obj;
    }
  }

  private Object handleErrorAndSuccessStatusCodes(
      ProceedingJoinPoint jp, ExtendedHttpStatus obj2, Object obj) {
    if (obj2.getSource().startsWith("5") || obj2.getSource().startsWith("4")) {
      sendEmail(httpErrorStatusEmailBodyParser(jp, obj2));
      return obj;
    } else {
      return obj;
    }
  }

  private Object handleUnknownException(ProceedingJoinPoint jp, Exception ex, Object obj) {
    sendEmail(unknownExceptionEmailBodyParser(jp, ex));
    killApp();
    return obj;
  }

  private Object handleResourceException(ProceedingJoinPoint jp, ResourceAccessException ex) {
    Object obj = new ExtendedHttpStatus(ex);
    sendEmail(resourceExceptionEmailBodyParser(jp, ex));
    return obj;
  }

  @Pointcut("execution(* com.farid.ahadli.httphealthcheck.service.SchedulerJob.job(..)) ")
  public void catchRunnableException() {}

  @Around(value = "catchRunnableException()")
  public Object wrapRunnableException(ProceedingJoinPoint jp) throws Throwable {
    Object obj = null;
    try {
      obj = jp.proceed();
    } catch (Throwable t) {
      log.error(
          "{} method threw {} at {}, stack trace {}",
          jp.getSignature().toShortString(),
          t.getClass().getSimpleName(),
          Instant.now(),
          t.getStackTrace());

      sendEmail("Unexpected error inside runnable, aborting app");
      killApp();
      return obj;
    }
    return obj;
  }

  @Pointcut(
      "execution(* com.farid.ahadli.httphealthcheck..*(..)) && !catchRunnableException() && !apiCall()")
  public void catchOtherExceptions() {}

  @AfterThrowing(pointcut = "catchOtherExceptions()", throwing = "t")
  public void wrapOtherExceptions(JoinPoint jp, Throwable t) {
    log.error(
        "{} method threw {} at {}",
        jp.getSignature().toShortString(),
        t.getClass().getSimpleName(),
        Instant.now());
  }

  private void killApp() {
    int exitCode = SpringApplication.exit(context, () -> 1);
    System.exit(exitCode);
  }

  private void sendEmail(String body) {
    emailUtil.sendMail("Error Status Code", body, emailReceivers);
  }

  private String resourceExceptionEmailBodyParser(JoinPoint jp, ResourceAccessException ex) {
    return "error in url "
        + jp.getArgs()[0]
        + "related to socket connection "
        + ex.getCause().getClass().getSimpleName();
  }

  private String httpErrorStatusEmailBodyParser(JoinPoint jp, ExtendedHttpStatus status) {
    return "error in url " + jp.getArgs()[0] + "with the error code " + status.getSource();
  }

  private String unknownExceptionEmailBodyParser(JoinPoint jp, Exception ex) {
    return "error in url "
        + jp.getArgs()[0]
        + " unknown exception of type "
        + ex.getCause().getClass().getSimpleName();
  }
}
