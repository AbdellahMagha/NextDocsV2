export interface JwtPayload {
  sub?: string;
  roles?: string[];
  exp?: number;
}

export function decodeJwtPayload(token: string): JwtPayload | null {
  try {
    const base64Url = token.split('.')[1];
    if (!base64Url) {
      return null;
    }

    const base64 = base64Url
      .replace(/-/g, '+')
      .replace(/_/g, '/');

    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);

    return JSON.parse(atob(padded)) as JwtPayload;
  } catch {
    return null;
  }
}

export function getRoles(token: string | null): string[] {
  if (!token) {
    return [];
  }

  return decodeJwtPayload(token)?.roles ?? [];
}

export function isTokenExpired(token: string | null): boolean {
  if (!token) {
    return true;
  }

  const exp = decodeJwtPayload(token)?.exp;

  if (!exp) {
    return true;
  }

  return exp * 1000 <= Date.now();
}

export function hasRole(token: string | null, role: string): boolean {
  const roles = getRoles(token);
  return roles.includes(`ROLE_${role}`) || roles.includes(role);
}

/**
 * Normalise un rôle au format standard (sans préfixe ROLE_)
 * Gère les formats "ROLE_ADMIN", "ROLE_MANAGER", "ROLE_EMPLOYEE" et leurs variantes sans préfixe
 */
export function normalizeRole(role: string): string {
  if (!role) return 'EMPLOYEE';
  
  // Supprime le préfixe ROLE_ s'il existe
  const normalized = role.replace(/^ROLE_/, '').toUpperCase();
  
  // Vérifie que le rôle est valide
  const validRoles = ['ADMIN', 'MANAGER', 'EMPLOYEE'];
  return validRoles.includes(normalized) ? normalized : 'EMPLOYEE';
}

/**
 * Extrait et normalise le premier rôle depuis un token JWT
 */
export function getPrimaryRole(token: string | null): string {
  const roles = getRoles(token);
  if (roles.length === 0) return 'EMPLOYEE';
  
  return normalizeRole(roles[0]);
}
