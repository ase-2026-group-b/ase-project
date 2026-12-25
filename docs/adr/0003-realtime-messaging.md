# ADR-0003: Real-time messaging with STOMP over WebSocket

- **Status:** Accepted
- **Date:** 2026-12-24
- **Deciders:** Group B

## Context

Private messages and notifications have to reach users in real time. Conversations must stay
available after the chat is closed. They take place between accepted contacts and later also between
an applicant and a recruiting team.

## Options considered

1. Polling – no delayed delivery and, but unnecessary requests
2. Server-Sent Events – simple and sufficient for pushing but two-way traffic has higher latency
3. STOMP over WebSocket – supported by Spring including delivery to single users, client libraries
   exist for web and Android and needs proxy configuration

## Decision

We use STOMP over WebSocket, but only for pushing data from the server to the clients:

- Messages are sent over REST. They are stored like all other data and are pushed after the database commit.
- The access token is sent in the STOMP `CONNECT` frame. Clients may subscribe only to their own two queues and cannot send messages over the WebSocket.
- Access to a conversation depends only on its list of participants. The feature that creates a conversation decides who takes part, so recruiting teams need no change to the messaging code.

## Consequences

- After a reconnect, clients load what they missed over REST.
- The token is checked only when connecting. An open connection therefore keeps receiving data after the token has expired (currently 1h), until it is closed or the user logs out.
