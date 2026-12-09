const { createSolexServer } = require("./server");

const port = Number(process.env.PORT || 8080);
const { server } = createSolexServer();

server.listen(port, () => {
  console.log(`SOLEX Telecom Backend listening on port ${port}`);
});
