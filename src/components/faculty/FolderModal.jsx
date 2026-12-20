import { useState, useEffect } from "react";
import { FolderPlus, Pencil } from "lucide-react";
import { Dialog } from "../ui/dialog";
import { Button } from "../ui/button";
import { Input } from "../ui/input";

export function FolderModal({
  open,
  onClose,
  mode = "create", // "create" | "rename"
  initialName = "",
  subjectName = "",
  onSubmit,
}) {
  const [name, setName] = useState(initialName);
  const [error, setError] = useState("");

  useEffect(() => {
    if (open) {
      setName(initialName || "");
      setError("");
    }
  }, [open, initialName]);

  const handleSubmit = (e) => {
    e.preventDefault();
    const trimmed = name.trim();
    if (!trimmed) {
      setError("Please enter a folder name.");
      return;
    }
    if (trimmed.length < 2) {
      setError("Folder name must be at least 2 characters.");
      return;
    }
    onSubmit?.(trimmed);
    onClose?.();
  };

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title={mode === "rename" ? "Rename Folder" : "Create New Folder"}
      description={
        mode === "rename"
          ? "Update the folder name inside your assigned subject."
          : subjectName
          ? `Add a unit, topic, or lab folder in ${subjectName}.`
          : "Organize course materials into a new folder."
      }
      maxWidth="max-w-md"
    >
      <form onSubmit={handleSubmit} className="p-5 space-y-4">
        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1.5">
            Folder Name <span className="text-red-500">*</span>
          </label>
          <Input
            autoFocus
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              if (error) setError("");
            }}
            placeholder="e.g., Unit 4 - Application Layer"
          />
          {error && <p className="mt-1.5 text-xs text-red-600">{error}</p>}
        </div>
        <div className="flex items-center justify-end gap-2 pt-2">
          <Button variant="secondary" size="sm" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant="primary" size="sm">
            {mode === "rename" ? (
              <>
                <Pencil className="h-3.5 w-3.5" />
                Save Name
              </>
            ) : (
              <>
                <FolderPlus className="h-3.5 w-3.5" />
                Create Folder
              </>
            )}
          </Button>
        </div>
      </form>
    </Dialog>
  );
}
