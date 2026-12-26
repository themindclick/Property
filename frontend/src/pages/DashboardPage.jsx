import { useEffect, useState } from 'react';
import PriorityInbox from '../components/dashboard/PriorityInbox.jsx';
import SalesChart from '../components/dashboard/SalesChart.jsx';
import StatCard from '../components/dashboard/StatCard.jsx';
import { currentUser, stats as initialStats } from '../data/mock.js';
import { api } from '../lib/api.js';

function getGreeting(date) {
  const hour = date.getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
}

function formatToday(date) {
  const weekday = date.toLocaleDateString('en-GB', { weekday: 'long' });
  const month = date.toLocaleDateString('en-GB', { month: 'long' });
  return `${weekday}, ${date.getDate()} ${month}`;
}

function normalizeStats(payload) {
  if (Array.isArray(payload?.stats) && payload.stats.length > 0) return payload.stats;
  if (Array.isArray(payload) && payload.length > 0) return payload;
  return initialStats;
}

export default function DashboardPage() {
  const now = new Date();
  const [stats, setStats] = useState(initialStats);
  const [firstName, setFirstName] = useState(currentUser.firstName);
  const [salesData, setSalesData] = useState(null);
  const [priorityItems, setPriorityItems] = useState(null);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await api.dashboard();
        if (!active || !data) return;

        setStats(normalizeStats(data));
        if (data.user?.firstName) setFirstName(data.user.firstName);
        if (data.salesSeries ?? data.chart) {
          setSalesData(data.salesSeries ?? data.chart);
        }
        if (Array.isArray(data.priorityInbox)) {
          setPriorityItems(data.priorityInbox);
        }
      } catch {
        // Keep initial mock data if backend call fails.
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="mx-auto max-w-[1280px] px-4 py-7 sm:px-7">
      <p className="text-xs font-bold uppercase tracking-[0.12em] text-emerald-600">
        {formatToday(now)}
      </p>
      <h2 className="mt-2 text-[32px] font-bold leading-tight tracking-tight text-slate-900">
        {getGreeting(now)}, {firstName}
      </h2>
      <p className="mt-1.5 text-[15px] text-slate-500">
        Here’s what’s happening across your sales pipeline today.
      </p>

      <div className="mt-7 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {stats.map((stat, idx) => (
          <StatCard key={stat.id ?? stat.label ?? idx} {...stat} />
        ))}
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-[3fr_2fr]">
        <SalesChart data={salesData} />
        <PriorityInbox items={priorityItems} />
      </div>
    </div>
  );
}