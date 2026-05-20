import { MongoClient } from "mongodb";

export async function createFavoritesRepo({ uri, dbName, collName }) {
  const client = new MongoClient(uri);
  await client.connect();
  const coll = client.db(dbName).collection(collName);

  // Ensure unique event IDs
  await coll.createIndex({ id: 1 }, { unique: true });

  return {
    async all() {
      return coll.find({}).sort({ _addedAt: -1 }).toArray(); // newest first
    },

    async add(ev) {
      try {
        await coll.updateOne(
          { id: ev.id },
          { $set: { ...ev, _addedAt: new Date() } },
          { upsert: true }
        );
      } catch (err) {
        if (err.code === 11000) {
          console.warn(`Duplicate favorite ignored: ${ev.id}`);
        } else {
          throw err;
        }
      }
    },

    async remove(id) {
      await coll.deleteOne({ id });
    },

    async has(id) {
      return !!(await coll.findOne({ id }));
    },

    async close() {
      await client.close();
    },
  };
}
