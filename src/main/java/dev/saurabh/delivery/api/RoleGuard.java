package dev.saurabh.delivery.api;
/** Demo RBAC: X-Role: viewer (read-only) | operator (can act). Real OIDC/JWT is Phase C. */
public final class RoleGuard {
  private RoleGuard(){}
  public static class ForbiddenException extends RuntimeException{public ForbiddenException(String m){super(m);}}
  public static void requireOperator(String role){
    if(!"operator".equalsIgnoreCase(role==null?"":role.trim()))
      throw new ForbiddenException("Viewer role is read-only. Fix: switch to operator role to perform this action.");
  }
}
