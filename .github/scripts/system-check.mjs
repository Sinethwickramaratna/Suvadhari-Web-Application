// End-to-end check of a running Suvadhari system (Node 20+, no dependencies).
// Two new patients sign up, one invites the other to a family network, and the invitation must
// arrive as a notification. That path uses the client's APIs, both databases and every internal call
// between the services.
//
// It creates accounts, so run it only against a throwaway database, with admin_api on MAIL_ENABLED=false.
import { readFile } from 'node:fs/promises'
import { setTimeout as sleep } from 'node:timers/promises'

const env = process.env
const ADMIN = env.ADMIN_API_URL ?? 'http://localhost:5000'
const FAMILY = env.FAMILY_API_URL ?? 'http://localhost:5001'
const NOTIFICATION = env.NOTIFICATION_API_URL ?? 'http://localhost:5002'
const CLIENT = env.CLIENT_URL ?? 'http://localhost:3001'
const ADMIN_LOG = env.ADMIN_API_LOG ?? 'Backend/admin_api/logs/general.log'
const START_TIMEOUT_MS = 180_000

const PASSWORD = 'Str0ng!Pass'
const run = Date.now().toString(36)

function assert(condition, message) {
  if (!condition) throw new Error(message)
}

async function call(method, url, { token, body, expect = 200 } = {}) {
  const response = await fetch(url, {
    method,
    headers: {
      ...(body && { 'Content-Type': 'application/json' }),
      ...(token && { Authorization: `Bearer ${token}` }),
    },
    body: body && JSON.stringify(body),
    signal: AbortSignal.timeout(20_000),
  })
  const text = await response.text()
  assert(response.status === expect, `${method} ${url}: expected ${expect}, got ${response.status} ${text.slice(0, 500)}`)
  return text
}

const api = async (...args) => JSON.parse(await call(...args))

/** Retries until the attempt returns something truthy; reports the last error on timeout. */
async function eventually(what, timeoutMs, attempt) {
  const deadline = Date.now() + timeoutMs
  let lastError
  do {
    try {
      const result = await attempt()
      if (result) return result
    } catch (error) {
      lastError = error
    }
    await sleep(1000)
  } while (Date.now() < deadline)
  throw new Error(`Timed out waiting for ${what}`, { cause: lastError })
}

async function step(name, action) {
  const result = await action()
  console.log(`ok - ${name}`)
  return result
}

async function signUp(firstName, gender, nationalId) {
  const username = `${firstName.toLowerCase()}.${run}`
  const email = `${username}@example.com`
  await call('POST', `${ADMIN}/api/auth/register`, {
    expect: 202,
    body: {
      role: 'Patient', username, email, password: PASSWORD, firstName, lastName: 'Perera',
      legalFullName: `${firstName} Perera`, phoneNumber: '+94 71 000 0000', gender, dateOfBirth: '1990-04-12',
      nationalId, residentialAddress: '1 Galle Road, Colombo 03', provinceId: 1, districtId: 11,
      weight: 60.5, bloodType: 'O+',
    },
  })
  const code = await eventually(`the sign-up code of ${email} in ${ADMIN_LOG}`, 15_000, async () => {
    const line = (await readFile(ADMIN_LOG, 'utf8')).split('\n').findLast((l) => l.includes(` to ${email}. Code: `))
    return line?.match(/Code: (\d{6})/)?.[1]
  })
  await call('POST', `${ADMIN}/api/auth/register/verify`, { expect: 201, body: { email, code } })
  const session = await api('POST', `${ADMIN}/api/auth/login`, {
    body: { identifier: username, password: PASSWORD, rememberMe: false },
  })
  return { token: session.accessToken, patientId: session.user.profileId }
}

async function main() {
  await Promise.all(
    Object.entries({ admin_api: ADMIN, family_api: FAMILY, notification_api: NOTIFICATION }).map(([name, url]) =>
      step(`${name} is healthy`, () =>
        eventually(`${name} to become healthy`, START_TIMEOUT_MS, async () =>
          (await api('GET', `${url}/actuator/health`)).status === 'UP')),
    ),
  )

  await step('client serves the app', async () => {
    const html = await eventually('the client', START_TIMEOUT_MS, () => call('GET', `${CLIENT}/`))
    assert(html.includes('id="root"'), 'The client page has no #root element')
  })

  await step('protected endpoints reject anonymous requests', () =>
    Promise.all([
      call('GET', `${ADMIN}/api/patient/dashboard`, { expect: 401 }),
      call('GET', `${FAMILY}/api/family-groups`, { expect: 401 }),
      call('GET', `${NOTIFICATION}/api/notifications`, { expect: 401 }),
    ]))

  const kasun = await step('first patient signs up, verifies and logs in', () => signUp('Kasun', 'Male', '199010345678'))
  const nimal = await step('second patient signs up, verifies and logs in', () => signUp('Nimal', 'Male', '199010345679'))

  await step('dashboard returns the data given at sign-up', async () => {
    const { patient } = await api('GET', `${ADMIN}/api/patient/dashboard`, { token: kasun.token })
    assert(patient.patientId === kasun.patientId, `Wrong patient on the dashboard: ${JSON.stringify(patient)}`)
    assert(patient.weight === 60.5 && patient.bloodType === 'O+', `Wrong readings: ${JSON.stringify(patient)}`)
  })

  const invitation = await step('first patient creates a family network and invites the second', async () => {
    const group = await api('POST', `${FAMILY}/api/family-groups`, {
      token: kasun.token, expect: 201, body: { familyName: 'Perera family' },
    })
    const added = await api('POST', `${FAMILY}/api/family-groups/${group.id}/members`, {
      token: kasun.token, expect: 201,
      body: {
        firstName: 'Nimal', lastName: 'Perera', relation: 'BROTHER', relativeOfMemberId: group.myMemberId,
        invitePatientId: nimal.patientId,
      },
    })
    assert(added.invitation?.id, `No invitation was created: ${JSON.stringify(added)}`)
    return added.invitation
  })

  await step('second patient is notified of the invitation', () =>
    eventually('the invitation notification', 30_000, async () => {
      const feed = await api('GET', `${NOTIFICATION}/api/notifications`, { token: nimal.token })
      return feed.items.some((n) => n.type === 'FAMILY_INVITATION_RECEIVED' && n.referenceId === invitation.id)
    }))

  await step('second patient accepts and joins the network', async () => {
    await call('POST', `${FAMILY}/api/family-invitations/${invitation.id}/accept`, { token: nimal.token })
    const groups = await api('GET', `${FAMILY}/api/family-groups`, { token: nimal.token })
    assert(groups.length === 1, `Expected one family network, got ${JSON.stringify(groups)}`)
  })
}

try {
  await main()
  console.log('The system works.')
} catch (error) {
  console.error('FAILED -', error)
  process.exitCode = 1
}
