import { RoleName } from './role.model';

export interface UpdateUserRequest {

  firstName: string;

  lastName: string;

  email: string;

  role: RoleName;

  status: string;

}