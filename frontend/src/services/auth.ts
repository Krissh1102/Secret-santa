import { AuthenticationDetails, CognitoUser, CognitoUserPool, CognitoUserAttribute } from 'amazon-cognito-identity-js';

const pool = new CognitoUserPool({
  UserPoolId: import.meta.env.VITE_COGNITO_USER_POOL_ID ?? 'unset_unset',
  ClientId: import.meta.env.VITE_COGNITO_CLIENT_ID ?? 'unset',
});
const user = (email: string) => new CognitoUser({ Username: email, Pool: pool });
const wrap = <T,>(run: (ok: (v: T) => void, fail: (e: Error) => void) => void) =>
  new Promise<T>((resolve, reject) => run(resolve, reject));

export const auth = {
  signUp: (email: string, password: string, name: string) =>
    wrap<void>((ok, fail) => pool.signUp(email, password, [new CognitoUserAttribute({ Name: 'name', Value: name })], [],
      (e) => (e ? fail(e) : ok()))),
  confirm: (email: string, code: string) =>
    wrap<void>((ok, fail) => user(email).confirmRegistration(code, true, (e) => (e ? fail(e) : ok()))),
  resend: (email: string) => wrap<void>((ok, fail) => user(email).resendConfirmationCode((e) => (e ? fail(e) : ok()))),
  signIn: (email: string, password: string) =>
    wrap<void>((ok, fail) => user(email).authenticateUser(new AuthenticationDetails({ Username: email, Password: password }),
      { onSuccess: () => ok(), onFailure: fail })),
  forgot: (email: string) => wrap<void>((ok, fail) => user(email).forgotPassword({ onSuccess: () => ok(), onFailure: fail })),
  reset: (email: string, code: string, password: string) =>
    wrap<void>((ok, fail) => user(email).confirmPassword(code, password, { onSuccess: () => ok(), onFailure: fail })),
  signOut: () => pool.getCurrentUser()?.signOut(),
  /** The ID token, refreshed by the SDK when expired. Null when signed out. */
  token: () => wrap<string | null>((ok) => {
    const current = pool.getCurrentUser();
    if (!current) return ok(null);
    current.getSession((e: Error | null, s: { isValid(): boolean; getIdToken(): { getJwtToken(): string } } | null) =>
      ok(e || !s?.isValid() ? null : s.getIdToken().getJwtToken()));
  }),
};
