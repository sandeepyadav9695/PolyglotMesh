
const languages = [
    { label: "Python", value: "python", icon: "🐍" },
    { label: "JavaScript", value: "javascript", icon: "🟨" },
    { label: "Java", value: "java", icon: "☕" },
    { label: "C", value: "c", icon: "🔵" },
    { label: "Ruby", value: "ruby", icon: "💎" }
];

export default function LanguageSelector({
                                             language,
                                             onLanguageChange,
                                         }) {
    return (
        <div className="language-toolbar">
            <div className="language-tabs">
                {languages.map((item) => (
                    <button
                        key={item.value}
                        type="button"
                        className={`language-tab ${
                            language === item.value ? "active" : ""
                        }`}
                        onClick={() => onLanguageChange(item.value)}
                    >
                        <span>{item.icon}</span>
                        {item.label}
                    </button>
                ))}
            </div>

            <span className="language-label">
                {language.toUpperCase()}
            </span>
        </div>
    );
}
