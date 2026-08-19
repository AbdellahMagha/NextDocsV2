import { User } from './user.model';

export interface Team {
  id: string;
  name: string;
  description?: string;
  departmentId: string;
  managerId?: string;
  managerName?: string;
  memberIds?: string[];
  members?: User[];
  createdAt: string;
}

export interface TeamRequest {
  name: string;
  description?: string;
  departmentId: string;
  managerId?: string;
}