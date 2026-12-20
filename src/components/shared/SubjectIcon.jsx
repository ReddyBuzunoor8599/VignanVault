import {
  Network,
  Cpu,
  Database,
  Sigma,
  BrainCircuit,
  Code2,
  Layers,
  Terminal,
  Server,
  Braces,
  GitBranch,
  BarChart3,
  Activity,
  Zap,
  Flame,
  Building2,
  Globe,
  BookOpen,
} from "lucide-react";

const ICON_MAP = {
  Network,
  Cpu,
  Database,
  Sigma,
  BrainCircuit,
  Code2,
  Layers,
  Terminal,
  Server,
  Braces,
  GitBranch,
  BarChart3,
  Activity,
  Zap,
  Flame,
  Building2,
  Globe,
  BookOpen,
};

export function SubjectIcon({ name = "BookOpen", className = "h-5 w-5" }) {
  const Icon = ICON_MAP[name] || BookOpen;
  return <Icon className={className} />;
}
