import HomeClient from "@/components/home/HomeClient";
import { getList, type ListItem } from "@/services/publicApi";

/** amarcircular.com. The newest circulars are read here on the server, so search engines see their links. */
export default async function HomePage() {
  let latest: ListItem[] = [];
  try {
    latest = (await getList("latest", "all"))?.items.slice(0, 8) ?? [];
  } catch {
    /* the page still works without the strip */
  }
  return <HomeClient latest={latest} />;
}
