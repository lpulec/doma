// Development mock of docs/openapi/service.yaml. Data live in memory, every sign-in gets its own copy.
import { randomUUID } from 'node:crypto';
import { createServer, type IncomingMessage, type ServerResponse } from 'node:http';
import type { components } from '../src/app/core/api/schema.ts';
import {
  BROKEN_EMAIL,
  createHouseholds,
  EMAILS,
  GOOGLE_EMAIL,
  PASSWORD,
  type Household,
  type Member,
} from './data.ts';
import { createMealPlanBooks, type MealPlanBooks } from './meal-plans-data.ts';
import { handleMealPlans } from './meal-plans.ts';
import { handleRecipes, INGREDIENT_UNITS } from './recipes.ts';
import { createRecipeBooks, type RecipeBooks } from './recipes-data.ts';
import {
  conflict,
  failOn,
  notFound,
  ProblemError,
  text,
  textError,
  type Body,
  type Reply,
} from './reply.ts';
import { createShoppingListBooks, type ShoppingListBooks } from './shopping-lists-data.ts';
import { handleShoppingLists } from './shopping-lists.ts';

type Schemas = components['schemas'];
type MemberRequest = Schemas['MemberRequest'];
type CreateHouseholdRequest = Schemas['CreateHouseholdRequest'];

interface Session {
  readonly email: string;
  readonly households: Household[];
  readonly recipes: RecipeBooks;
  readonly mealPlans: MealPlanBooks;
  readonly shoppingLists: ShoppingListBooks;
}

const PORT = Number(process.env['MOCK_PORT'] ?? 8081);
const DEFAULT_DELAY = Number(process.env['MOCK_DELAY'] ?? 0);
const AUTH_COOKIE = 'DOMA_AUTH';
const CSRF_COOKIE = 'XSRF-TOKEN';
const CLEAR_AUTH = { 'Set-Cookie': `${AUTH_COOKIE}=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0` };

const sessions = new Map<string, Session>();

function readCookies(request: IncomingMessage): Map<string, string> {
  const pairs = (request.headers.cookie ?? '').split(';').map((pair) => pair.trim().split('='));
  return new Map(pairs.map(([name, value]) => [name, value ?? '']));
}

async function readBody(request: IncomingMessage): Promise<Body> {
  const chunks: Buffer[] = [];
  for await (const chunk of request) {
    chunks.push(chunk as Buffer);
  }
  if (chunks.length === 0) {
    return {};
  }
  try {
    const parsed: unknown = JSON.parse(Buffer.concat(chunks).toString('utf8'));
    return typeof parsed === 'object' && parsed !== null ? (parsed as Body) : {};
  } catch {
    throw new ProblemError(400, 'VALIDATION_FAILED');
  }
}

function signIn(email: string): Record<string, string> {
  const token = randomUUID();
  sessions.set(token, {
    email,
    households: createHouseholds(),
    recipes: createRecipeBooks(),
    mealPlans: createMealPlanBooks(),
    shoppingLists: createShoppingListBooks(),
  });
  return { 'Set-Cookie': `${AUTH_COOKIE}=${token}; Path=/; HttpOnly; SameSite=Lax` };
}

const isAcceptedBy = (session: Session) => (member: Member) =>
  member.access === 'ACCEPTED' && member.email === session.email;

const ownHousehold = (session: Session) =>
  session.households.find((household) => household.members.some(isAcceptedBy(session)));

function toMembership(session: Session, household: Household): Schemas['Membership'] {
  const member = household.members.find(isAcceptedBy(session));
  if (!member) {
    throw notFound();
  }
  return { householdId: household.id, householdName: household.name, member };
}

function currentUser(session: Session): Schemas['CurrentUser'] {
  const household = ownHousehold(session);
  return {
    email: session.email,
    memberships: household ? [toMembership(session, household)] : [],
    // Pending invitations of the signed-in e-mail across all households.
    invitations: session.households.flatMap(({ id, name, members }) =>
      members
        .filter((member) => member.access === 'INVITED' && member.email === session.email)
        .map((member) => ({ id: member.id, householdId: id, householdName: name })),
    ),
  };
}

function login(body: Body): Reply {
  const email = text(body['email']).toLowerCase();
  const password = typeof body['password'] === 'string' ? body['password'] : '';
  failOn([...textError('email', email, 254), ...textError('password', password, 72)]);
  if (!EMAILS.includes(email) || password !== PASSWORD) {
    throw new ProblemError(401, 'INVALID_CREDENTIALS');
  }
  return { status: 204, headers: signIn(email) };
}

function answerInvitation(session: Session, id: string, accept: boolean): Reply {
  const household = session.households.find(({ members }) =>
    members.some((member) => member.id === id),
  );
  const member = household?.members.find((candidate) => candidate.id === id);
  if (!household || member?.access !== 'INVITED' || member.email !== session.email) {
    throw notFound();
  }
  if (!accept) {
    member.access = 'DECLINED';
    return { status: 204 };
  }
  if (ownHousehold(session)) {
    throw conflict('ALREADY_IN_HOUSEHOLD');
  }
  member.access = 'ACCEPTED';
  return { status: 200, body: toMembership(session, household) };
}

function createHousehold(session: Session, body: Body): Reply {
  const request: CreateHouseholdRequest = {
    name: text(body['name']),
    founderName: text(body['founderName']),
  };
  failOn([...textError('name', request.name), ...textError('founderName', request.founderName)]);
  if (ownHousehold(session)) {
    throw conflict('ALREADY_IN_HOUSEHOLD');
  }
  const household: Household = {
    id: randomUUID(),
    name: request.name,
    members: [
      {
        id: randomUUID(),
        name: request.founderName,
        type: 'ADULT',
        role: 'ADMIN',
        access: 'ACCEPTED',
        email: session.email,
      },
    ],
  };
  session.households.push(household);
  return { status: 201, body: household };
}

function parseMember(body: Body): MemberRequest {
  const name = text(body['name']);
  const email = text(body['email']).toLowerCase();
  const { type, role } = body;
  const errors = textError('name', name);
  if (type !== 'ADULT' && type !== 'CHILD') {
    errors.push({ field: 'type', code: 'INVALID' });
  }
  if (role !== 'ADMIN' && role !== 'MEMBER') {
    errors.push({ field: 'role', code: 'INVALID' });
  }
  if (type === 'CHILD' && role === 'ADMIN') {
    errors.push({ field: 'role', code: 'CHILD_CANNOT_BE_ADMIN' });
  }
  if (email === '') {
    errors.push(...(type === 'ADULT' ? textError('email', email) : []));
  } else if (email.length > 254) {
    errors.push({ field: 'email', code: 'TOO_LONG' });
  } else if (!/^[^\s@]+@[^\s@]+$/.test(email)) {
    errors.push({ field: 'email', code: 'INVALID_EMAIL' });
  }
  failOn(errors);
  return {
    name,
    type: type as MemberRequest['type'],
    role: role as MemberRequest['role'],
    ...(email ? { email } : {}),
  };
}

function checkEmailIsFree(household: Household, email: string | undefined, ownId?: string): void {
  if (email && household.members.some((member) => member.email === email && member.id !== ownId)) {
    throw conflict('EMAIL_ALREADY_USED');
  }
}

/** Replaces the members unless that would leave the household without an accepted administrator. */
function replaceMembers(household: Household, members: Member[]): void {
  if (!members.some(({ role, access }) => role === 'ADMIN' && access === 'ACCEPTED')) {
    throw conflict('LAST_ADMIN');
  }
  household.members = members;
}

function changeMembers(
  household: Household,
  method: string,
  memberId: string | undefined,
  body: Body,
): Reply {
  if (memberId === undefined) {
    const request = parseMember(body);
    checkEmailIsFree(household, request.email);
    const member: Member = {
      id: randomUUID(),
      ...request,
      access: request.email ? 'INVITED' : 'NONE',
    };
    household.members.push(member);
    return { status: 201, body: member };
  }
  const current = household.members.find((member) => member.id === memberId);
  if (!current) {
    throw notFound();
  }
  if (method === 'DELETE') {
    replaceMembers(
      household,
      household.members.filter((member) => member !== current),
    );
    return { status: 204 };
  }
  const request = parseMember(body);
  checkEmailIsFree(household, request.email, memberId);
  const invitedOrNone = request.email ? 'INVITED' : 'NONE';
  const updated: Member = {
    id: memberId,
    ...request,
    access: request.email === current.email ? current.access : invitedOrNone,
  };
  replaceMembers(
    household,
    household.members.map((member) => (member === current ? updated : member)),
  );
  return { status: 200, body: updated };
}

function handleHousehold(
  session: Session,
  method: string,
  path: string,
  query: URLSearchParams,
  body: Body,
): Reply {
  const [, , id, members, memberId, ...rest] = path.split('/');
  const household = session.households.find((candidate) => candidate.id === id);
  const membership = household?.members.find(isAcceptedBy(session));
  if (!household || !membership) {
    throw notFound();
  }
  if (session.email === BROKEN_EMAIL) {
    throw new ProblemError(500, 'INTERNAL_ERROR');
  }
  if (members === undefined && method === 'GET') {
    return { status: 200, body: household };
  }
  if (members === 'recipes' || members === 'recipe-labels') {
    const user = { household, membership, email: session.email };
    return handleRecipes(session.recipes, user, {
      method,
      resource: path.split('/').slice(3),
      query,
      body,
    });
  }
  if (members === 'meal-plans' || members === 'shopping-lists') {
    const user = { household, membership, email: session.email };
    const recipes = session.recipes[household.id] ?? { recipes: [], labels: [] };
    const resource = path.split('/').slice(3);
    if (members === 'meal-plans') {
      return handleMealPlans(session.mealPlans, recipes, user, method, resource, body);
    }
    const sources = { recipes, plans: session.mealPlans[household.id] ?? [] };
    return handleShoppingLists(session.shoppingLists, sources, user, method, resource, body);
  }
  const allowed = memberId === undefined ? ['POST'] : ['PUT', 'DELETE'];
  if (members !== 'members' || rest.length > 0 || !allowed.includes(method)) {
    throw notFound();
  }
  if (membership.role !== 'ADMIN') {
    throw new ProblemError(403, 'FORBIDDEN');
  }
  return changeMembers(household, method, memberId, body);
}

function handlePublic(route: string, body: Body): Reply | undefined {
  switch (route) {
    case 'GET /health':
      return { status: 200 };
    case 'GET /auth/methods':
      return { status: 200, body: { methods: ['PASSWORD', 'GOOGLE'] } };
    case 'POST /auth/login':
      return login(body);
    case 'GET /auth/google':
      return { status: 302, headers: { Location: '/', ...signIn(GOOGLE_EMAIL) } };
    case 'POST /auth/logout':
      return { status: 204, headers: CLEAR_AUTH };
    default:
      return undefined;
  }
}

function handlePrivate(
  session: Session,
  method: string,
  path: string,
  query: URLSearchParams,
  body: Body,
): Reply {
  if (method === 'GET' && path === '/me') {
    return { status: 200, body: currentUser(session) };
  }
  if (method === 'POST' && path === '/households') {
    return createHousehold(session, body);
  }
  if (method === 'GET' && path === '/ingredient-units') {
    return { status: 200, body: { units: INGREDIENT_UNITS } };
  }
  const invitation = /^\/invitations\/([^/]+)\/(accept|decline)$/.exec(path);
  if (method === 'POST' && invitation) {
    return answerInvitation(session, invitation[1], invitation[2] === 'accept');
  }
  if (path.startsWith('/households/')) {
    return handleHousehold(session, method, path, query, body);
  }
  throw notFound();
}

async function handle(request: IncomingMessage, cookies: Map<string, string>): Promise<Reply> {
  const method = request.method ?? 'GET';
  const { pathname, searchParams } = new URL(request.url ?? '/', 'http://mock');
  const path = pathname.replace(/^\/api/, '');
  const csrf = cookies.get(CSRF_COOKIE);
  if (method !== 'GET' && (!csrf || request.headers['x-xsrf-token'] !== csrf)) {
    throw new ProblemError(403, 'FORBIDDEN');
  }
  const body = await readBody(request);
  const reply = handlePublic(`${method} ${path}`, body);
  if (reply) {
    return reply;
  }
  const session = sessions.get(cookies.get(AUTH_COOKIE) ?? '');
  if (!session) {
    throw new ProblemError(401, 'UNAUTHENTICATED');
  }
  return handlePrivate(session, method, path, searchParams, body);
}

function send(response: ServerResponse, reply: Reply, csrf: string | undefined): void {
  const contentType = reply.status >= 400 ? 'application/problem+json' : 'application/json';
  const cookies = [
    ...(csrf ? [] : [`${CSRF_COOKIE}=${randomUUID()}; Path=/; SameSite=Lax`]),
    ...(reply.headers?.['Set-Cookie'] ? [reply.headers['Set-Cookie']] : []),
  ];
  response.writeHead(reply.status, {
    ...reply.headers,
    ...(cookies.length > 0 ? { 'Set-Cookie': cookies } : {}),
    ...(reply.body === undefined ? {} : { 'Content-Type': contentType }),
    'Cache-Control': 'no-store',
  });
  response.end(reply.body === undefined ? undefined : JSON.stringify(reply.body));
}

async function serve(request: IncomingMessage, response: ServerResponse): Promise<void> {
  const cookies = readCookies(request);
  const delay = Number(request.headers['x-mock-delay'] ?? DEFAULT_DELAY);
  if (delay > 0) {
    await new Promise((resolve) => setTimeout(resolve, delay));
  }
  let reply: Reply;
  try {
    reply = await handle(request, cookies);
  } catch (error) {
    const { problem } =
      error instanceof ProblemError ? error : new ProblemError(500, 'INTERNAL_ERROR');
    reply = { status: problem.status, body: problem };
  }
  send(response, reply, cookies.get(CSRF_COOKIE));
}

createServer((request, response) => void serve(request, response)).listen(PORT, () => {
  console.log(`Mock API: http://localhost:${PORT}/api`);
});
