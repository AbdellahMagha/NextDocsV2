import { Team } from './team.model';

export interface Department {
  id: string;
  name: string;
  description?: string;
  companyId?: string;
  teamCount?: number;
  teams?: Team[];
  createdAt: string;
}
export interface DepartmentRequest {
  name: string;
  description?: string;
  companyId?: string;
}