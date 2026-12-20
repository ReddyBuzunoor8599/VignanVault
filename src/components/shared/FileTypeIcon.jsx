import {
  FileText,
  FileSpreadsheet,
  FileImage,
  FileVideo,
  FileAudio,
  FileArchive,
  Presentation,
  FileCode2,
  File,
} from "lucide-react";
import { cn } from "../../lib/utils";

const TYPE_STYLES = {
  pdf: { icon: FileText, bg: "bg-red-50", text: "text-red-600", border: "border-red-100" },
  doc: { icon: FileText, bg: "bg-blue-50", text: "text-blue-600", border: "border-blue-100" },
  docx: { icon: FileText, bg: "bg-blue-50", text: "text-blue-600", border: "border-blue-100" },
  ppt: { icon: Presentation, bg: "bg-amber-50", text: "text-amber-600", border: "border-amber-100" },
  pptx: { icon: Presentation, bg: "bg-amber-50", text: "text-amber-600", border: "border-amber-100" },
  xls: { icon: FileSpreadsheet, bg: "bg-emerald-50", text: "text-emerald-600", border: "border-emerald-100" },
  xlsx: { icon: FileSpreadsheet, bg: "bg-emerald-50", text: "text-emerald-600", border: "border-emerald-100" },
  csv: { icon: FileSpreadsheet, bg: "bg-teal-50", text: "text-teal-600", border: "border-teal-100" },
  txt: { icon: FileCode2, bg: "bg-slate-100", text: "text-slate-600", border: "border-slate-200" },
  zip: { icon: FileArchive, bg: "bg-slate-100", text: "text-slate-700", border: "border-slate-200" },
  rar: { icon: FileArchive, bg: "bg-slate-100", text: "text-slate-700", border: "border-slate-200" },
  jpg: { icon: FileImage, bg: "bg-sky-50", text: "text-sky-600", border: "border-sky-100" },
  jpeg: { icon: FileImage, bg: "bg-sky-50", text: "text-sky-600", border: "border-sky-100" },
  png: { icon: FileImage, bg: "bg-sky-50", text: "text-sky-600", border: "border-sky-100" },
  mp4: { icon: FileVideo, bg: "bg-indigo-50", text: "text-indigo-600", border: "border-indigo-100" },
  mp3: { icon: FileAudio, bg: "bg-violet-50", text: "text-violet-600", border: "border-violet-100" },
};

export function FileTypeIcon({ type = "file", size = "md", className }) {
  const key = type.toLowerCase();
  const style = TYPE_STYLES[key] || {
    icon: File,
    bg: "bg-slate-100",
    text: "text-slate-500",
    border: "border-slate-200",
  };
  const Icon = style.icon;

  const sizeMap = {
    sm: { box: "h-8 w-8 rounded-lg", icon: "h-4 w-4" },
    md: { box: "h-10 w-10 rounded-xl", icon: "h-5 w-5" },
    lg: { box: "h-12 w-12 rounded-xl", icon: "h-6 w-6" },
  };
  const s = sizeMap[size] || sizeMap.md;

  return (
    <div
      className={cn(
        "flex shrink-0 items-center justify-center border",
        style.bg,
        style.text,
        style.border,
        s.box,
        className
      )}
    >
      <Icon className={cn("stroke-[1.75]", s.icon)} />
    </div>
  );
}
