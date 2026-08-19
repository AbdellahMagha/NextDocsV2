export interface User {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: string;
  status: string;
  createdAt: string;
  departmentId?: string;
  teamId?: string;
  departmentName?: string;
  teamName?: string;
  phone?: string;  // NOUVEAU
}