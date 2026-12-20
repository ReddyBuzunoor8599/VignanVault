import { useNavigate } from "react-router-dom";
import { Compass } from "lucide-react";
import { EmptyState } from "../../components/ui/empty-state";
import { Button } from "../../components/ui/button";

export function NotFoundPage() {
  const navigate = useNavigate();
  return (
    <div className="min-h-screen flex items-center justify-center bg-[#F7F8FA] p-6">
      <div className="w-full max-w-md">
        <EmptyState
          icon={Compass}
          title="Page not found"
          description="The page you tried to access does not exist in VignanVault."
          action={
            <Button variant="primary" size="sm" onClick={() => navigate("/")}>
              Go to Home
            </Button>
          }
        />
      </div>
    </div>
  );
}
