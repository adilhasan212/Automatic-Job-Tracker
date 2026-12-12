import { Suspense } from "react";
import Tracker from "@/components/Tracker";

export default function Home() {
  // Suspense is required because Tracker reads ?demo=1 from the URL.
  return (
    <Suspense>
      <Tracker />
    </Suspense>
  );
}
