import { clsx } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * Merges Tailwind class names cleanly without conflicts.
 */
export function cn(...inputs) {
  return twMerge(clsx(inputs));
}

/**
 * All supported academic file extensions accepted by VignanVault frontend.
 */
export const ALLOWED_EXTENSIONS = [
  "pdf",
  "doc",
  "docx",
  "ppt",
  "pptx",
  "xls",
  "xlsx",
  "txt",
  "csv",
  "zip",
  "rar",
  "jpg",
  "jpeg",
  "png",
  "mp4",
  "mp3",
];

/**
 * Extracts normalized file extension from a file name.
 */
export function getFileExtension(fileName = "") {
  const parts = fileName.split(".");
  if (parts.length < 2) return "file";
  return parts.pop().toLowerCase();
}

/**
 * Human-readable label for a file extension.
 */
export function getFileTypeLabel(ext = "") {
  const map = {
    pdf: "PDF Document",
    doc: "Word Document",
    docx: "Word Document",
    ppt: "Presentation",
    pptx: "Presentation",
    xls: "Spreadsheet",
    xlsx: "Spreadsheet",
    txt: "Text Note",
    csv: "CSV Dataset",
    zip: "ZIP Archive",
    rar: "RAR Archive",
    jpg: "JPEG Image",
    jpeg: "JPEG Image",
    png: "PNG Image",
    mp4: "Video Lecture",
    mp3: "Audio Lecture",
  };
  return map[ext.toLowerCase()] || `${ext.toUpperCase()} File`;
}

/**
 * Determines whether a file can be previewed inline inside FilePreviewModal.
 */
export function isPreviewable(ext = "") {
  const e = ext.toLowerCase();
  return [
    "pdf",
    "doc",
    "docx",
    "ppt",
    "pptx",
    "xls",
    "xlsx",
    "txt",
    "csv",
    "jpg",
    "jpeg",
    "png",
    "mp4",
    "mp3",
  ].includes(e);
}

/**
 * Formats bytes into readable KB/MB/GB strings.
 */
export function formatFileSize(bytes) {
  if (bytes === undefined || bytes === null || Number.isNaN(bytes)) return "—";
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  const val = bytes / Math.pow(k, i);
  return `${val >= 10 || i === 0 ? val.toFixed(0) : val.toFixed(1)} ${sizes[i]}`;
}

/**
 * Formats an ISO date string into concise academic display format.
 */
export function formatDate(dateString) {
  if (!dateString) return "—";
  const date = new Date(dateString);
  if (Number.isNaN(date.getTime())) return dateString;
  return date.toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

/**
 * Formats a date string into a relative "2 days ago" label.
 */
export function formatRelativeDate(dateString) {
  if (!dateString) return "—";
  const date = new Date(dateString);
  const now = new Date();
  const diffMs = now.getTime() - date.getTime();
  const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));
  if (diffDays <= 0) return "Today";
  if (diffDays === 1) return "Yesterday";
  if (diffDays < 7) return `${diffDays} days ago`;
  if (diffDays < 30) {
    const weeks = Math.floor(diffDays / 7);
    return `${weeks} ${weeks === 1 ? "week" : "weeks"} ago`;
  }
  return formatDate(dateString);
}

/**
 * Returns initials from a full name (e.g., "Dr. Anitha Rao" -> "AR").
 */
export function getInitials(name = "") {
  const cleaned = name
    .replace(/^(Dr\.|Prof\.|Mr\.|Ms\.|Mrs\.)\s*/i, "")
    .trim();
  const parts = cleaned.split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "VV";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}
