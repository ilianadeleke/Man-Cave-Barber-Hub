/**
 * Auth0 Post-Login Action: "Assign Default Customer Role & Add Token Claims" (MCBH-15)
 *
 * Auth0 settings are not in Git, so this is the copy of record of the Action deployed on the tenant.
 * If you change the Action in the dashboard, update this file in the same pull request.
 *
 * HOW THE ROLE IS PICKED
 * - The user already has at least one Auth0 role (BARBER or ADMIN given by the owner, or CUSTOMER
 *   from an earlier login): nothing is assigned, the existing roles are kept.
 * - The user has no role (a new account from the sign-up page or from "Continue with Google"):
 *   CUSTOMER is assigned through the Management API.
 * So a barber account must get its BARBER role in Auth0 BEFORE its first login (the Manage Employees
 * story must do this when it creates the account). Otherwise the barber would get CUSTOMER here.
 *
 * WHAT IT ADDS TO THE TOKENS
 * - https://mancave-barberhub/roles           access + ID token: used by the gateway (hasRole) and the frontend
 * - https://mancave-barberhub/email           access token: Auth0 doesn't put the email in API access tokens
 * - https://mancave-barberhub/email_verified  access token: the gateway blocks booking until it is true
 * The Action also runs when the SPA refreshes its tokens, so email_verified becomes true as soon as
 * the customer clicks "I verified my email" on /verify-email (it asks for new tokens).
 *
 * SET UP (Auth0 dashboard)
 * 1. Actions > Library > Build Custom. Name: the title above. Trigger: Login / Post Login.
 * 2. Dependencies: auth0 @ 4.x (pin the major version: the method names changed in v5).
 * 3. Secrets:
 *      DOMAIN            the tenant domain, e.g. man-cave-barber-hub.ca.auth0.com
 *      CLIENT_ID         M2M application authorized for the Management API
 *      CLIENT_SECRET     (scopes needed here: read:roles, create:role_members)
 *      CUSTOMER_ROLE_ID  User Management > Roles > CUSTOMER > Role ID
 * 4. Deploy, then Actions > Triggers > post-login: drag it into the flow and click Apply.
 */
exports.onExecutePostLogin = async (event, api) => {
  const namespace = 'https://mancave-barberhub';
  let roles = event.authorization?.roles ?? [];

  if (roles.length === 0) {
    const { ManagementClient } = require('auth0');
    const management = new ManagementClient({
      domain: event.secrets.DOMAIN,
      clientId: event.secrets.CLIENT_ID,
      clientSecret: event.secrets.CLIENT_SECRET,
    });
    await management.users.assignRoles(
      { id: event.user.user_id },
      { roles: [event.secrets.CUSTOMER_ROLE_ID] },
    );
    roles = ['CUSTOMER'];
  }

  api.accessToken.setCustomClaim(`${namespace}/roles`, roles);
  api.idToken.setCustomClaim(`${namespace}/roles`, roles);
  api.accessToken.setCustomClaim(`${namespace}/email`, event.user.email);
  api.accessToken.setCustomClaim(`${namespace}/email_verified`, event.user.email_verified);
};
