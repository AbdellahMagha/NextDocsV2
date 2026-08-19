import { RoleName } from './role.model';

export interface CreateUserRequest {

  firstName: string;

  lastName: string;

  email: string;

  role: RoleName;

}